package org.example.endpoint;

import jakarta.servlet.http.HttpSession;
import jakarta.websocket.*;
import jakarta.websocket.server.ServerEndpoint;
import lombok.extern.slf4j.Slf4j;
import org.apache.logging.log4j.util.Strings;
import org.example.card.Card;
import org.example.card.ccg.neutral.ThePlayer;
import org.example.endpoint.handler.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.util.stream.Collectors;
import org.example.auth.SessionConstants;
import org.example.game.GameInfo;
import org.example.game.PlayerDeck;
import org.example.game.PlayerInfo;
import org.example.system.Database;
import org.example.system.GsonConfig;
import org.example.system.WebSocketConfig;
import org.example.system.WebSocketConfigurator;
import org.example.system.util.Msg;
import com.google.gson.Gson;
import com.google.gson.reflect.TypeToken;
import java.lang.reflect.Type;
import org.reflections.Reflections;
import org.reflections.util.ConfigurationBuilder;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.DependsOn;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.lang.reflect.Modifier;
import java.util.*;

import static org.example.system.Database.*;

@Slf4j
@ServerEndpoint(value = "/api/{name}", encoders = {
        GsonConfig.MyEncoder.class }, configurator = WebSocketConfigurator.CustomSpringConfigurator.class)
@Service
@DependsOn({ "chatHandler", "deckEditHandler", "gameHandler", "matchHandler" })
public class ApiServerEndpoint {

    @Autowired ChatHandler chatHandler;
    @Autowired DeckEditHandler deckEditHandler;
    @Autowired GameHandler gameHandler;
    @Autowired MatchHandler matchHandler;
    @Autowired CardSearchHandler cardSearchHandler;
    @Autowired Gson gson;
    @Autowired org.example.user.service.UserAccountService userAccountService;

    /** 可用于随机卡组的卡牌类（扫描一次后缓存；原来每个连接都要做一次全包反射扫描，很慢） */
    private static volatile List<Class<? extends Card>> randomDeckPool;

    private static List<Class<? extends Card>> randomDeckPool() {
        if (randomDeckPool == null) {
            synchronized (ApiServerEndpoint.class) {
                if (randomDeckPool == null) {
                    Set<Class<? extends Card>> subTypesOf =
                        new Reflections(new ConfigurationBuilder()
                            .filterInputsBy(s -> !s.contains("morecard"))
                            .forPackage("org.example.card"))
                            .getSubTypesOf(Card.class);
                    // 移除不符合的卡牌类型
                    subTypesOf.removeIf(aClass ->{
                        int modifiers = aClass.getModifiers();
                        return Modifier.isAbstract(modifiers) || Modifier.isStatic(modifiers)
                            || aClass.getName().contains("._derivant.")   // 衍生物
                            || org.example.card.HiddenCards.isHidden(aClass);   // 隐藏卡不进随机套牌
                    });
                    randomDeckPool = List.copyOf(subTypesOf);
                }
            }
        }
        return randomDeckPool;
    }

    @OnOpen
    public void onOpen(Session session, EndpointConfig config) throws IOException {
        // handle open event
        String name = session.getPathParameters().get("name");
        log.info("=== WebSocket连接开始 ===");
        log.info("Session ID: {}, Username: {}", session.getId(), name);

        // 先确定身份：已登录时以登录账号为准，不信任 URL 里的名字（否则谁都能冒充别人上线/占用别人的名字）
        Long userId = null;
        HttpSession httpSession = (HttpSession) config.getUserProperties().get(HttpSession.class.getName());
        if (httpSession != null) {
            try {
                userId = (Long) httpSession.getAttribute(SessionConstants.SESSION_USER_ID);
                String loginName = (String) httpSession.getAttribute(SessionConstants.SESSION_USERNAME);
                if (userId != null && Strings.isNotBlank(loginName)) {
                    name = loginName;
                }
            } catch (IllegalStateException e) {
                log.warn("HttpSession已失效 - Username: {}", name);
                userId = null;
            }
        }
        boolean nameRegistered;
        try {
            nameRegistered = userId == null && Strings.isNotBlank(name)
                && userAccountService.findByUsername(name).isPresent();
        } catch (RuntimeException e) {
            // 数据库连不上时，原来这里直接抛异常，连接停在“半初始化”状态（没有卡组），
            // 之后的 deck / joinRoom 指令全部空指针，客户端一直转圈。现在直接告诉玩家并断开。
            log.error("WebSocket连接时查询用户失败（数据库不可用？）- Username: {}", name, e);
            Msg.send(session, "服务器数据库暂不可用，请稍后再试");
            session.close();
            return;
        }
        if (nameRegistered) {
            // 未登录却使用已注册的用户名
            log.warn("未登录连接尝试使用已注册用户名: {}", name);
            Msg.send(session,"该用户名已注册，请先登录！");
            session.close();
            return;
        }

        if(Strings.isBlank(name)){
            log.warn("用户名无效 - Name: {}", name);
            Msg.send(session,"用户名无效！");
            session.close();
            return;
        }
        // 同一个名字已在线（同账号在别处登录）：踢掉旧连接，新连接接管
        if (userNames.containsValue(name)) {
            log.info("用户名已被使用，正在踢出旧连接 - Name: {}", name);
            List<Session> sessionsToRemove = new ArrayList<>();
            for (Map.Entry<Session, String> entry : userNames.entrySet()) {
                if (entry.getValue().equals(name)) {
                    sessionsToRemove.add(entry.getKey());
                }
            }
            for (Session oldSession : sessionsToRemove) {
                try {
                    if (oldSession.isOpen()) {
                        Msg.send(oldSession, "您的账号在其他地方登录！");
                        oldSession.close();
                    }
                } catch (IOException e) {
                    log.error("关闭旧连接失败", e);
                }
                // 显式移除，确保新连接可以立即注册
                userNames.remove(oldSession);
                sessionUserIds.remove(oldSession);
            }
        }
        session.getUserProperties().put("name",name);
        userNames.put(session,name);
        if (userId != null) {
            sessionUserIds.put(session, userId);
            try {
                userAccountService.recordLogin(userId);   // 记录登录活动
            } catch (RuntimeException e) {
                log.warn("记录登录活动失败 - UserId: {}", userId, e);
            }
            log.info("用户认证成功 - WebSocketSession: {}, UserId: {}, Username: {}", session.getId(), userId, name);
        } else {
            log.info("游客连接 - WebSocketSession: {}, Username: {}", session.getId(), name);
        }

        // region 默认卡组：游客随机一副预设牌组（游客只能用预设）；登录用户给一副随机 30 张（之后可用 usedeck/setdeck 换）
        PlayerDeck playerDeck = new PlayerDeck();
        playerDeck.setLeaderClass(ThePlayer.class);
        if (userId == null) {
            DeckEditHandler.applyPreset(playerDeck, DeckEditHandler.randomPresetName());
        } else {
            List<Class<? extends Card>> classes = new ArrayList<>(randomDeckPool());
            Collections.shuffle(classes);
            playerDeck.getActiveDeck().addAll(classes.subList(0, Math.min(30, classes.size())).stream().map(Class::getName).toList());
        }
        userDecks.put(session, playerDeck);
        // endregion
        Msg.send(session,name + "登录成功！");
        final int size = userNames.size();
        WebSocketConfig.broadcast("【全体】有玩家登陆了游戏！当前在线："+ size +"人");

        log.info("=== WebSocket连接完成 ===");
        log.info("当前在线人数: {}, 已认证用户数: {}", userNames.size(), sessionUserIds.size());
    }

    @OnClose
    public void onClose(Session session) {
        // handle close event
        // 注意：userNames / sessionUserIds 要等对局结算完再移除（见 finally），
        // 否则断线判负时查不到名字和 userId，弥留之国结算会漏掉
        userDecks.remove(session);// 原来没移除，每个连接都会留下一副卡组（内存泄漏）
        matchHandler.onDisconnect(session);// 从弥留之国 AI 等待池移除
        try {
            String room = userRoom.get(session);
            if(room==null)return;

            GameInfo info = roomGame.get(room);
            if(info!=null){
                // 断线判负：在锁内结算，避免和对手/计时器的操作交错
                synchronized (info) {
                    if (!info.isGameset()) {
                        PlayerInfo player = info.playerBySession(session);
                        PlayerInfo enemy = info.anotherPlayerBySession(session);
                        info.msg(player.getName() + "已断开连接！");
                        try {
                            info.setEndReason("disconnect");
                            info.gameset(enemy);
                        } catch (RuntimeException e) {
                            if (!"Game Set".equals(e.getMessage())) log.error("断线结算异常", e);
                        }
                    }
                }
                userRoom.remove(session);
                return;
            }
            // 释放资源
            roomGame.remove(room);
            userRoom.remove(session);
            matchHandler.clearWaitingIfMatches(session, room);
        } finally {
            sessionUserIds.remove(session);
            userNames.remove(session);
            WebSocketConfig.broadcast("【全体】有玩家退出了游戏！当前在线："+ userNames.size() +"人");
        }
    }

    @OnMessage
    public void onMessage(String msg, Session session) {
        // handle message event
        try {
            if (!userDecks.containsKey(session)) {
                // 连接没有完成初始化（例如 onOpen 中途失败），不处理任何指令
                Msg.warn(session, "连接未完成初始化，请重新登录");
                return;
            }

            String trimmed = msg.trim();
            String param = "";
            String command = trimmed;

            // 检查是否是JSON格式的消息
            if (trimmed.startsWith("{") && trimmed.endsWith("}")) {
                Type type = new TypeToken<Map<String, Object>>() {
                }.getType();
                Map<String, Object> jsonMsg = gson.fromJson(trimmed, type);
                String messageType = (String) jsonMsg.get("type");
                Map<String, Object> data = (Map<String, Object>) jsonMsg.get("data");

                switch (messageType) {
                    case "search_cards" -> cardSearchHandler.searchCards(session, data);
                    case "update_deck" -> deckEditHandler.setdeck(session, gson.toJson(data));
                    case "chat_global" -> chatHandler.handleGlobalChat(session, (String) data.get("content"));
                    case "chat_private" -> {
                        Double targetId = (Double) data.get("targetId");
                        chatHandler.handlePrivateChat(session, targetId.longValue(), (String) data.get("content"));
                    }
                    default -> Msg.send(session, "不支持的JSON消息类型！");
                }
                return;
            }

            int delimiterIndex = trimmed.indexOf("::");
            int delimiterLength = 2;
            if (delimiterIndex < 0) {
                delimiterIndex = trimmed.indexOf(':');
                delimiterLength = 1;
            }
            if (delimiterIndex >= 0) {
                command = trimmed.substring(0, delimiterIndex);
                if (delimiterIndex + delimiterLength < trimmed.length()) {
                    param = trimmed.substring(delimiterIndex + delimiterLength);
                }
            }

            // 兼容：如果没有使用"::"分隔，但命令包含空格（如 "discover 1"），把空格后的部分视为参数
            if (command.contains(" ")) {
                String[] parts = command.split("\\s+", 2);
                command = parts[0];
                if (param.isBlank() && parts.length > 1) {
                    param = parts[1];
                }
            }

            switch (command) {
                case "joinRoom" -> matchHandler.joinRoom(session, param);
                case "leave" -> matchHandler.leave(session);
                case "cancelAISearch" -> matchHandler.cancelBorderlandAISearch(session);

                case "deck" -> deckEditHandler.deck(session);
                case "usedeck" -> deckEditHandler.usedeck(session, param);
                case "setdeck" -> deckEditHandler.setdeck(session, param);
                case "chat" -> chatHandler.chat(session, param);
                case "challenge" -> {
                    try {
                        Long targetId = Long.parseLong(param);
                        matchHandler.handleChallengeRequest(session, targetId);
                    } catch (NumberFormatException e) {
                        Msg.send(session, "无效的用户ID");
                    }
                }

                // 对局内指令统一走 handleGameCommand：串行化 + 统一的空对局检查
                case "swap", "play", "attack", "discover", "skill", "end", "test" ->
                    handleGameCommand(session, command, param);
                default -> Msg.send(session,"不存在的指令！");
            }
        }catch (Exception e){
            if (!"Game Set".equals(e.getMessage())) {
                log.error("处理指令异常: msg={}", msg, e);
                try {
                    Msg.warn(session, "服务器处理该指令时出错");
                } catch (Exception ignored) {
                    // 连接可能已经关闭
                }
            }
        }

    }

    /**
     * 执行对局内指令。
     * <p>
     * 同一局游戏的状态（GameInfo）会被多个线程同时访问：两名玩家各自的 WebSocket 线程、
     * 房间的回合超时计时器线程、AI 行动。这里对 GameInfo 加锁，保证同一时刻只有一个指令在改动对局，
     * 避免“双方同时换牌导致游戏开始两次”“结束回合与超时同时触发导致跳过对手回合”等问题。
     */
    private void handleGameCommand(Session session, String command, String param) {
        String room = userRoom.get(session);
        GameInfo info = room == null ? null : roomGame.get(room);
        if (info == null) {
            Msg.warn(session, "当前不在对局中！");
            return;
        }
        synchronized (info) {
            if (info.isGameset()) return;
            try {
                switch (command) {
                    case "swap" -> gameHandler.swap(session, param);
                    case "play" -> gameHandler.play(session, param);
                    case "attack" -> gameHandler.attack(session, param);
                    case "discover" -> gameHandler.discover(session, param);
                    case "skill" -> gameHandler.skill(session, param);
                    case "end" -> gameHandler.end(session, param);
                    case "test" -> gameHandler.test(session);
                    default -> { }
                }
            } catch (RuntimeException e) {
                // gameset() 通过抛出 "Game Set" 结束调用栈，属于正常流程；
                // Leader.skill 等在条件不满足时会先给玩家发提示，再抛无消息的 RuntimeException 中断操作，也不算错误
                boolean expected = "Game Set".equals(e.getMessage())
                    || (e.getClass() == RuntimeException.class && e.getMessage() == null);
                if (!expected) {
                    log.error("处理对局指令异常: command={}, param={}", command, param, e);
                }
            } catch (StackOverflowError e) {
                // 不让 Error 冒泡到 Tomcat（会直接关闭连接，玩家被判断线负）
                log.error("处理对局指令栈溢出: command={}, param={}", command, param, e);
                Msg.warn(session, "服务器处理该操作时出错，请重试其他操作");
            }
        }
    }

    @OnError
    public void onError(Throwable t) {
        // handle error event
    }

}
