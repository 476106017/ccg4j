package org.example.endpoint.handler;

import jakarta.websocket.EncodeException;
import jakarta.websocket.Session;
import lombok.extern.slf4j.Slf4j;
import org.apache.logging.log4j.util.Strings;
import org.example.card.Card;
import org.example.card.ccg.neutral.ThePlayer;
import org.example.constant.DeckPreset;
import org.example.game.Leader;
import org.example.game.PlayerDeck;
import org.example.system.Database;
import org.example.system.util.Msg;
import org.example.user.entity.UserDeck;
import org.example.user.service.UserDeckService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.util.*;

import static org.example.system.Database.userDecks;

@Service
@Slf4j
public class DeckEditHandler {

    @Autowired
    private UserDeckService userDeckService;

    public void deck(Session client) throws IOException, EncodeException {
        PlayerDeck playerDeck = userDecks.get(client);
        if (playerDeck == null) {
            Msg.warn(client, "不存在的用户，请重新登录");
            return;
        }
        Msg.send(client,"myDeck",playerDeck.describe());
    }

    public void setdeck(Session client, String data) throws IOException, EncodeException {

        if (Strings.isBlank(data)) {
            Msg.warn(client, "牌组无效");
            return;
        }
        final List<String> cardNames = Arrays.stream(data.split("#")).filter(s -> !s.trim().equals("")).toList();

        if (cardNames.size() > 100) {
            Msg.warn(client, "牌组最多100张牌！");
            return;
        }
        List<String> newDeck = new ArrayList<>();
        cardNames.forEach(name -> {
            Card prototype = Database.getPrototypeByName(name);
            if (prototype != null) {
                String code;
                if (prototype.getClass().getName().startsWith("org.example.card.data.DataDrivenCard$")) {
                    code = "data:" + prototype.getName();
                } else {
                    code = prototype.getClass().getName();
                }
                newDeck.add(code);
            }
        });
        if (newDeck.size() < 10) {
            Msg.warn(client, "牌组至少需要10张牌！");
            return;
        }
        final PlayerDeck playerDeck = userDecks.get(client);
        if (playerDeck == null) {
            Msg.warn(client, "不存在的用户，请重新登录");
            return;
        }
        playerDeck.setActiveDeck(newDeck);
        playerDeck.setDeckName("我的卡组");
        Msg.send(client, "myDeck", playerDeck.describe());
    }

    public void usedeck(Session client, String data) throws IOException, EncodeException {

        final Map<String, List<Class<? extends Card>>> decks = DeckPreset.decks;
        if (Strings.isBlank(data)) {
            // region 如果不输入选择牌组，则返回全部牌组
            List<Map<String, Object>> allDecks = new ArrayList<>((List<Map<String, Object>>) DeckPreset.describe());

            // 加入用户的自定义卡组
            Long userId = Database.sessionUserIds.get(client);
            if (userId != null) {
                List<UserDeck> userSavedDecks = userDeckService.listByUserId(userId);
                for (UserDeck ud : userSavedDecks) {
                    Map<String, Object> udMap = new HashMap<>();
                    udMap.put("name", ud.getDeckName());
                    udMap.put("type", "custom");
                    udMap.put("id", ud.getId());
                    allDecks.add(udMap);
                }
            }

            Msg.send(client, "presetDeck", allDecks);
            return;
            // endregion 如果不输入选择牌组，则返回全部牌组
        }

        PlayerDeck playerDeck = userDecks.get(client);
        if (playerDeck == null) {
            Msg.send(client, "不存在的用户，请刷新页面重新登录");
            return;
        }

        // 检查是否为用户自定义卡组
        if (data.startsWith("id:")) {
            try {
                Long deckId = Long.parseLong(data.substring(3));
                Long userId = Database.sessionUserIds.get(client);
                UserDeck ud = userDeckService.getById(deckId);
                if (ud != null && ud.getUserId().equals(userId)) {
                    List<String> codes = Arrays.stream(ud.getDeckData().split(","))
                            .map(String::trim)
                            .filter(s -> !s.isEmpty())
                            .toList();

                    playerDeck.getActiveDeck().clear();
                    playerDeck.getActiveDeck().addAll(codes);
                    playerDeck.setLeaderClass(ThePlayer.class);
                    playerDeck.setDeckName(ud.getDeckName());

                    Msg.send(client, "成功使用自定义牌组：" + ud.getDeckName());
                    Msg.send(client, "myDeck", playerDeck.describe());
                    return;
                }
            } catch (Exception e) {
                log.error("Load custom deck error", e);
            }
        }

        List<Class<? extends Card>> deck = decks.get(data);
        Class<? extends Leader> leader = DeckPreset.deckLeader.get(data);
        if (deck == null) {
            Msg.send(client, "不存在的牌组名字");
            return;
        }
        if (leader == null) {
            leader = ThePlayer.class;
        }

        List<String> activeDeck = playerDeck.getActiveDeck();
        activeDeck.clear();
        deck.stream().map(Class::getName).forEach(activeDeck::add);
        playerDeck.setLeaderClass(leader);
        playerDeck.setDeckName(data);

        Msg.send(client, "成功使用预设牌组：" + data);
        Msg.send(client,"myDeck",playerDeck.describe());
    }

}
