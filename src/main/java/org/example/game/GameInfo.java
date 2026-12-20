package org.example.game;

import jakarta.websocket.Session;
import lombok.Getter;
import lombok.Setter;
import lombok.extern.slf4j.Slf4j;
import org.example.card.*;
import org.example.constant.EffectTiming;
import org.example.game.ai.AiRegistry;
import org.example.system.GameConfig;
import org.example.system.util.Lists;
import org.example.system.util.Maps;
import org.example.system.util.Msg;
import org.example.system.util.SpringContext;

import java.io.Serializable;
import java.util.*;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.ScheduledFuture;
import java.util.concurrent.TimeUnit;
import java.util.stream.Collectors;

import static org.example.constant.CounterKey.PLAY_NUM;
import static org.example.constant.CounterKey.POISON;
import static org.example.system.Database.*;

@Slf4j
@Getter
@Setter
public class GameInfo implements Serializable {

    String room;

    // 连锁
    boolean canChain = true;
    int chainDeep = 3;
    boolean inSettle = false;
    int turn;
    int turnPlayer;
    int moreTurn = 0;// 追加回合
    boolean gameset = false;
    ScheduledFuture<?> rope;// 当前回合的超时任务
    transient int ropeToken = 0;// 回合令牌：每开始/结束一个回合都会变化，用来作废过期的超时任务
    List<Damage> incommingDamages = new ArrayList<>();
    Map<Card,EventType> events = new HashMap<>();
    // 使用队列保证先入先出（FIFO）处理效果实例，处理时新产生的效果会继续入队并被处理
    Queue<Effect.EffectInstance> effectInstances = new LinkedList<>();

    // 弥留之国：存储AI的初始卡组代码（用于结算时获取）
    private transient List<String> aiInitialDeckCodes;

    // 对战统计信息
    private transient long battleStartTime; // 对战开始时间（毫秒）
    private transient int totalTurns = 0; // 总回合数
    private transient String battleMode; // 对战模式：normal, borderland
    private transient String endReason; // 结束原因
    private transient List<String> battleLog = new ArrayList<>(); // 对战日志

    public boolean hasEvent(){
        return !incommingDamages.isEmpty() || !events.isEmpty();
    }

    /**
     * 添加对战日志
     */
    public void addBattleLog(String msg) {
        String logEntry = String.format("[T%d] %s", turn, msg);
        battleLog.add(logEntry);
        // 同时输出到控制台
        log.info("游戏日志: {}", logEntry);
    }

    public void setCanChain(boolean canChain) {
        if (canChain)
            msg("本场游戏已启用连锁");
        else
            msg("本场游戏已禁用连锁");

        this.canChain = canChain;
    }

    PlayerInfo[] playerInfos;

    public GameInfo(String room) {
        this.room = room;
        this.turn = 1;
        this.turnPlayer = 0;
        this.playerInfos = new PlayerInfo[2];
        this.playerInfos[0] = new PlayerInfo(this,true);
        this.playerInfos[1] = new PlayerInfo(this,false);

    }

    /**
     * 游戏重启（目前由普奇神父 Made in Heaven 触发）：双方用开局时的卡组重新发牌、重新换牌，
     * 触发重启的一方（当前回合玩家）成为先手。
     * <p>
     * 原来这里用 userDecks 重新取卡组：弥留之国用的是签证卡组、AI 没有会话，
     * userDecks.get(null) 直接空指针，对局卡死；而且还会注销 AI 控制器，AI 再也不行动。
     */
    public void resetGame(){
        msg("游戏重启！");
        resetCount++;
        ScheduledExecutorService oldScheduler = roomSchedule.remove(getRoom());
        if (oldScheduler != null) oldScheduler.shutdown();// 换牌完成后 GameHandler.swap 会重新创建
        if (rope != null) rope.cancel(false);
        ropeToken++;// 让已经排队的超时任务失效
        int first = turnPlayer;
        int second = 1 - turnPlayer;
        boolean[] ai = {playerInfos[0].isAiControlled(), playerInfos[1].isAiControlled()};
        Session[] sessions = initialSessions.clone();
        PlayerDeck[] decks = initialDecks.clone();
        String[] names = initialNames.clone();
        this.turn = 1;
        this.turnPlayer = 0;
        this.moreTurn = 0;
        this.playerInfos = new PlayerInfo[2];
        this.playerInfos[0] = new PlayerInfo(this,true);
        this.playerInfos[1] = new PlayerInfo(this,false);
        // AI 玩家不需要换牌，要在发牌前就标记好
        if (ai[first]) { playerInfos[0].setAiControlled(true); }
        if (ai[second]) { playerInfos[1].setAiControlled(true); }
        zeroTurnWithDecks(sessions[first], decks[first], names[first],
            sessions[second], decks[second], names[second]);
        for (PlayerInfo p : playerInfos) {
            if (p.isAiControlled()) p.setStep(0);
        }
    }

    // 开局参数（按座位 0/1 保存），用于游戏重启时用同样的卡组重新开始
    private transient int resetCount = 0;// 每次重启+1，endTurn 用它判断回合结束效果里是否发生了重启
    private transient Session[] initialSessions = new Session[2];
    private transient PlayerDeck[] initialDecks = new PlayerDeck[2];
    private transient String[] initialNames = new String[2];

    public void msg(String msg){
        try {
            Msg.send(thisPlayer().getSession(),msg);
            Msg.send(oppositePlayer().getSession(),msg);
            // 同时记录到对战日志
            addBattleLog(msg);// 内部已经 log.info，原来又 System.out.println 一遍，日志量翻倍
        } catch (Exception e) {
            e.printStackTrace();
        }
    }
    public void story(String msg){
        try {
            Msg.story(thisPlayer().getSession(),msg);
            Msg.story(oppositePlayer().getSession(),msg);
        } catch (Exception ignored) {}
    }

    public void msgTo(Session session, String msg){
        Msg.send(session,msg);
    }

    public void pushInfo(){
        final PlayerInfo thisPlayer = thisPlayer();
        thisPlayer.setDeckCount(thisPlayer.getDeck().size());
        final PlayerInfo oppositePlayer = oppositePlayer();
        oppositePlayer.setDeckCount(oppositePlayer.getDeck().size());
        // region 加载补充信息
        thisPlayer.getAreaAsCard().forEach(f->f.setSubMarkStr(f.getSubMark()));
        thisPlayer.getHand().forEach(f -> {
            f.setSubMarkStr(f.getSubMark());
            // 计算卡牌是否真正可用（前端高亮用）
            boolean playable = true;
            if (thisPlayer.getPpNum() < f.getCost()) {
                playable = false;
            } else if (f instanceof AreaCard && !(f instanceof org.example.card.EquipmentCard) &&
                    thisPlayer.getArea().size() >= thisPlayer.getAreaMax()) {
                playable = false;
            } else if (!thisPlayer.getHandPlayable().test(f)) {
                playable = false;
            } else if (f.getPlay() != null && f.getPlay().mustTarget()) {
                // 如果必须指定目标，检查是否有合法目标
                List<List<GameObj>> targetLists = f.getPlay().canTargets().get();
                if (targetLists.isEmpty() || targetLists.stream().anyMatch(List::isEmpty)) {
                    playable = false;
                }
            } else if (f instanceof org.example.card.EquipmentCard) {
                // 装备牌：必须有一个随从可装备
                if (thisPlayer.getAreaFollowsAsGameObj().isEmpty()
                        && oppositePlayer.getAreaFollowsAsGameObj().isEmpty()) {
                    playable = false;
                }
            }
            f.setCanPlay(playable);
        });

        // 英雄技能可用性（UI 高亮提示，独立于 canUseSkill 状态）
        Leader skillLeader = thisPlayer.getLeader();
        if (skillLeader != null) {
            boolean available = skillLeader.isCanUseSkill() && (thisPlayer.getPpNum() >= skillLeader.getSkillCost());
            if (available && skillLeader.isNeedTarget() && skillLeader.skillTargets().isEmpty()) {
                available = false;
            }
            skillLeader.setSkillAvailable(available);
        }
        oppositePlayer.getAreaAsCard().forEach(f->f.setSubMarkStr(f.getSubMark()));
        thisPlayer.getAreaFollowsAsFollow().forEach(FollowCard::refreshEquipmentInfo);
        oppositePlayer.getAreaFollowsAsFollow().forEach(FollowCard::refreshEquipmentInfo);
        thisPlayer.getAreaFollowsAsFollow().forEach(FollowCard::refreshAuraMark);
        oppositePlayer.getAreaFollowsAsFollow().forEach(FollowCard::refreshAuraMark);
        // endregion 加载补充信息
        thisPlayer.getAreaAsCard().forEach(f->f.setSubMarkStr(f.getSubMark()));
        thisPlayer.getAreaFollowsAsFollow().forEach(f->{
            // 回合可攻击数没有打满
            final boolean notAttacked = f.getTurnAttack() < f.getTurnAttackMax();
            // 状态正常
            final boolean normalStatus = !f.hasKeyword("缴械") && !f.hasKeyword("眩晕") && !f.hasKeyword("冻结");
            final boolean canAttack = notAttacked && normalStatus &&
                (f.getTurnAge() > 0 || f.hasKeyword("疾驰"));
            final boolean canDash = notAttacked && normalStatus &&
                (f.getTurnAge() == 0 && !f.hasKeyword("疾驰") && f.hasKeyword("突进"));

            f.setCanAttack(canAttack);
            f.setCanDash(canDash);
        });
        
        thisPlayer.refreshLeaderStatuses();
        oppositePlayer.refreshLeaderStatuses();

        if (rope != null && !rope.isDone()) {
            thisPlayer().setTurnRemainingSeconds((int) rope.getDelay(TimeUnit.SECONDS));
        } else {
            thisPlayer().setTurnRemainingSeconds(null);
            oppositePlayer().setTurnRemainingSeconds(null);
        }

        // 单元测试里没有 Spring 容器（也没有连接），只算状态不推送
        if (!SpringContext.isReady()) return;

        // 给每一方推送：自己的完整信息 + 对手的“脱敏”信息（手牌只给张数，不给具体卡牌）。
        // 原来直接把对手的 PlayerInfo 整个发过去，打开浏览器控制台就能看到对手手牌。
        Msg.send(thisPlayer.getSession(),"battleInfo",
            Maps.newMap("me", thisPlayer,"enemy", enemyView(oppositePlayer)));
        Msg.send(oppositePlayer.getSession(),"battleInfo",
            Maps.newMap("me", oppositePlayer,"enemy", enemyView(thisPlayer)));
    }

    /** 对手视角的玩家信息：手牌替换为等长的空对象数组，前端只用它画卡背 */
    private com.google.gson.JsonObject enemyView(PlayerInfo player){
        com.google.gson.Gson gson = SpringContext.getBean(com.google.gson.Gson.class);
        com.google.gson.JsonObject json = gson.toJsonTree(player).getAsJsonObject();
        com.google.gson.JsonArray hiddenHand = new com.google.gson.JsonArray();
        for (int i = 0; i < player.getHand().size(); i++) {
            hiddenHand.add(new com.google.gson.JsonObject());
        }
        json.add("hand", hiddenHand);
        return json;
    }

    public void msgToThisPlayer(String msg){
        Msg.send(thisPlayer().getSession(),msg);
    }
    public void msgToOppositePlayer(String msg){
        Msg.send(oppositePlayer().getSession(),msg);
    }

    public void measureLeader(){
        if(thisPlayer().getHp()<=0) {
            endReason = "hp_zero";
            addBattleLog(String.format("%s 生命值归零", thisPlayer().getName()));
            gameset(oppositePlayer());
        }
        if(oppositePlayer().getHp()<=0) {
            endReason = "hp_zero";
            addBattleLog(String.format("%s 生命值归零", oppositePlayer().getName()));
            gameset(thisPlayer());
        }
    }
    public void measureFollows(){
//        msg("——————结算卡牌状态——————");
        // 立即结算受伤状态
        List<Damage> incommingDamagesCopy = new ArrayList<>(incommingDamages);
        incommingDamages = new ArrayList<>();
        incommingDamagesCopy.forEach(damage->{
            damage.getTo().useEffects(EffectTiming.AfterDamaged,damage);
        });

        Map<Card, EventType> eventsCopy = events;
        events = new HashMap<>();
        // 再结算其他状态
        eventsCopy.forEach((card, type) -> {
            switch (type){
                case Destroy -> {
                    if(card instanceof AreaCard areaCard) areaCard.destroyed();
                }
            }
        });

        assert events.isEmpty();
    }

    /**
     * 对局结束：保存对战记录，按模式结算（弥留之国 AI/PVP 结算签证与卡牌，普通对战结算天梯积分），
     * 通知双方并释放房间资源，最后抛出 RuntimeException("Game Set") 终止当前调用栈
     * （调用方需要识别这个异常并当作正常结束处理）。
     */
    public void gameset(PlayerInfo winner){
        // 防止重复结算（例如同一次结算里双方先后被判定死亡、或结束后又收到断线事件）
        if (gameset) throw new RuntimeException("Game Set");
        AiRegistry.unregister(this);
        gameset = true;

        // 计算对战持续时间
        long battleDuration = (System.currentTimeMillis() - battleStartTime) / 1000; // 转换为秒

        String victoryMsg = "游戏结束,获胜者："+winner.getName();
        msg(victoryMsg);// msg() 内部已经写入对战日志，不用再 addBattleLog（原来会记两遍）
        addBattleLog(String.format("对战持续：%d秒，共%d回合", battleDuration, totalTurns));

        pushInfo();
        final Session winnerSession = winner.getSession();
        final PlayerInfo loser = anotherPlayerBySession(winnerSession);
        final Session loserSession = loser != null ? loser.getSession() : null;

        // 记录每日胜场 / 对局结果
        try {
            Long resultWinnerId = winnerSession != null ? sessionUserIds.get(winnerSession) : null;
            Long resultLoserId = loserSession != null ? sessionUserIds.get(loserSession) : null;
            org.example.user.service.UserAccountService userAccountService = org.example.system.util.SpringContext
                    .getBean(org.example.user.service.UserAccountService.class);
            if (resultWinnerId != null) userAccountService.recordGameResult(resultWinnerId, true);
            if (resultLoserId != null) userAccountService.recordGameResult(resultLoserId, false);
        } catch (Exception e) {
            log.error("Failed to record game result for daily win", e);
        }

        // 保存对战记录
        try {
            saveBattleRecord(winner, loser, battleDuration);
        } catch (Exception e) {
            log.error("保存对战记录失败", e);
        }

        // 如果是弥留之国模式，发送重定向消息并进行结算
        boolean isBorderlandMode = getRoom() != null && getRoom().startsWith("borderland-");
        if (isBorderlandMode) {
            // 弥留之国对战结算
            try {
                Long winnerId = winnerSession != null ? sessionUserIds.get(winnerSession) : null;
                Long loserId = loserSession != null ? sessionUserIds.get(loserSession) : null;

                if (winnerId != null && loserId == null) {
                    // 玩家击败AI的情况
                    try {
                        org.example.user.service.BorderlandService borderlandService =
                            org.example.system.util.SpringContext.getBean(org.example.user.service.BorderlandService.class);

                        // 使用带卡组参数的方法
                        if (aiInitialDeckCodes != null && !aiInitialDeckCodes.isEmpty()) {
                            String rewardCard = borderlandService.winAgainstAI(winnerId, aiInitialDeckCodes);
                            if (winnerSession != null) {
                                if (rewardCard != null && !rewardCard.isEmpty()) {
                                    Msg.send(winnerSession,"alert",String.format(
                                        "🎉 胜利！\n\n击败AI获得：\n• 卡牌：%s\n• 签证延长1天", rewardCard));
                                } else {
                                    Msg.send(winnerSession,"alert","🎉 胜利！\n\n击败AI获得：\n• 签证延长1天");
                                }
                            }
                            log.info("玩家 {} 在弥留之国击败了AI，获得卡牌 [{}]，签证延长1天", winnerId, rewardCard);
                        } else {
                            // 如果没有AI卡组信息，只延长天数
                            borderlandService.winAgainstAI(winnerId);
                            if (winnerSession != null) {
                                Msg.send(winnerSession,"alert","🎉 胜利！\n\n签证延长1天");
                            }
                            log.info("玩家 {} 在弥留之国击败了AI，签证延长1天", winnerId);
                        }
                        
                        // 保存战斗记录到数据库
                        org.example.user.service.BorderlandBattleLogService battleLogService =
                            org.example.system.util.SpringContext.getBean(org.example.user.service.BorderlandBattleLogService.class);
                        
                        String winnerUserName = winnerSession != null ? userNames.get(winnerSession) : "未知玩家";
                        
                        BorderlandBattleLog victoryLog = new BorderlandBattleLog(
                            "victory",
                            winnerUserName,
                            "弥留AI",
                            winnerUserName,
                            null
                        );
                        battleLogService.save(victoryLog);
                        broadcastBattleLog(victoryLog);
                    } catch (Exception e) {
                        log.error("弥留之国AI对战结算失败", e);
                        if (winnerSession != null) {
                            Msg.send(winnerSession,"alert","胜利！但结算出现错误");
                        }
                    }
                } else if (winnerId == null && loserId != null) {
                    // AI击败玩家的情况
                    try {
                        org.example.user.service.BorderlandService borderlandService =
                            org.example.system.util.SpringContext.getBean(org.example.user.service.BorderlandService.class);

                        borderlandService.loseAgainstAI(loserId);
                        if (loserSession != null) {
                            Msg.send(loserSession,"alert","💀 失败！\n\n被AI击败：\n• 签证失效\n• 卡组清空\n• 进入1分钟惩罚期");
                        }
                        
                        // 保存战斗记录到数据库 (1分钟 = 60秒)
                        org.example.user.service.BorderlandBattleLogService battleLogService =
                            org.example.system.util.SpringContext.getBean(org.example.user.service.BorderlandBattleLogService.class);
                        
                        String loserUserName = loserSession != null ? userNames.get(loserSession) : "未知玩家";
                        
                        BorderlandBattleLog defeatLog = new BorderlandBattleLog(
                            "defeat",
                            loserUserName,
                            "弥留AI",
                            "弥留AI",
                            60  // 1分钟惩罚
                        );
                        battleLogService.save(defeatLog);
                        broadcastBattleLog(defeatLog);
                        
                        log.info("玩家 {} 在弥留之国输给了AI，签证失效，进入惩罚期", loserId);
                    } catch (Exception e) {
                        log.error("弥留之国AI对战失败结算错误", e);
                        if (loserSession != null) {
                            Msg.send(loserSession,"alert","失败！结算出现错误");
                        }
                    }
                } else if (winnerId != null && loserId != null) {
                    // 玩家对玩家的情况（PVP入侵模式）
                    try {
                        org.example.user.service.BorderlandService borderlandService =
                            org.example.system.util.SpringContext.getBean(org.example.user.service.BorderlandService.class);

                        // 获取败者的卡组和天数信息
                        org.example.user.entity.BorderlandVisa loserVisa = borderlandService.getVisaStatus(loserId);
                        int loserCards = 0;
                        int loserDays = 0;
                        if (loserVisa != null) {
                            String deckData = loserVisa.getDeckData();
                            loserCards = (deckData != null && !deckData.isEmpty()) ? deckData.split(",").length : 0;
                            loserDays = loserVisa.getDaysRemaining();
                        }

                        borderlandService.settleBattle(winnerId, loserId, false);

                        if (winnerSession != null) {
                            Msg.send(winnerSession,"alert",String.format(
                                "🎉 PVP胜利！\n\n夺取对手：\n• %d张卡牌\n• %d天签证",
                                loserCards, loserDays));
                        }
                        if (loserSession != null) {
                            Msg.send(loserSession,"alert",String.format(
                                "💀 PVP失败！\n\n失去全部：\n• %d张卡牌\n• %d天签证\n• 进入24小时惩罚期",
                                loserCards, loserDays));
                        }
                        
                        // 保存战斗记录到数据库 (24小时 = 86400秒)
                        org.example.user.service.BorderlandBattleLogService battleLogService =
                            org.example.system.util.SpringContext.getBean(org.example.user.service.BorderlandBattleLogService.class);
                        
                        String winnerUserName = winnerSession != null ? userNames.get(winnerSession) : "未知玩家";
                        String loserUserName = loserSession != null ? userNames.get(loserSession) : "未知玩家";
                        
                        BorderlandBattleLog pvpLog = new BorderlandBattleLog(
                            "victory",
                            winnerUserName,
                            loserUserName,
                            winnerUserName,
                            86400  // 败者24小时惩罚
                        );
                        battleLogService.save(pvpLog);
                        broadcastBattleLog(pvpLog);

                        log.info("弥留之国PVP结算: 胜者={}, 败者={}", winnerId, loserId);
                    } catch (Exception e) {
                        log.error("弥留之国PVP结算失败", e);
                        if (winnerSession != null) {
                            Msg.send(winnerSession,"alert","PVP胜利！但结算出现错误");
                        }
                        if (loserSession != null) {
                            Msg.send(loserSession,"alert","PVP失败！结算出现错误");
                        }
                    }
                }
            } catch (Exception e) {
                log.error("弥留之国结算失败", e);
            }

            // 最后发送重定向
            if (winnerSession != null) {
                Msg.send(winnerSession, "redirect", "borderland.html");
            }
            if (loserSession != null) {
                Msg.send(loserSession, "redirect", "borderland.html");
            }
        } else {
            // 普通模式：双方都是登录用户时结算天梯积分。
            // 原来 RatingService.settleBattle 写好了却没有任何地方调用，天梯分永远不变
            String winText = "你赢了！";
            String loseText = "你输了！";
            try {
                Long winnerId = winnerSession != null ? sessionUserIds.get(winnerSession) : null;
                Long loserId = loserSession != null ? sessionUserIds.get(loserSession) : null;
                if (winnerId != null && loserId != null && !winnerId.equals(loserId)) {
                    org.example.user.service.RatingService ratingService =
                        SpringContext.getBean(org.example.user.service.RatingService.class);
                    int[] delta = ratingService.settleBattle(winnerId, loserId);
                    winText += "\n天梯积分 +" + delta[0];
                    loseText += "\n天梯积分 " + delta[1];
                }
            } catch (Exception e) {
                log.error("天梯积分结算失败", e);
            }
            if (winnerSession != null) {
                Msg.send(winnerSession,"alert",winText);
            }
            if (loserSession != null) {
                Msg.send(loserSession,"alert",loseText);
            }
        }

        // 释放资源
        roomGame.remove(getRoom());
        // 退出房间
        try {
            Session thisSession = thisPlayer().getSession();
            Session oppositeSession = oppositePlayer().getSession();

            if (thisSession != null) {
                userRoom.remove(thisSession);
                msgToThisPlayer("离开房间成功");
            }
            if (oppositeSession != null) {
                userRoom.remove(oppositeSession);
                msgToOppositePlayer("离开房间成功");
            }

            if (rope != null) {
                // 用 cancel(false)：gameset 可能就是在计时器线程里被调用的，cancel(true) 会中断自己
                rope.cancel(false);
            }
            ScheduledExecutorService ses = roomSchedule.get(getRoom());
            if (ses != null) {
                ses.shutdown();
                roomSchedule.remove(getRoom());
            }
        }catch (Exception e){e.printStackTrace();}
        throw new RuntimeException("Game Set");
    }

    public PlayerInfo thisPlayer(){
        return playerInfos[turnPlayer];
    }
    public PlayerInfo oppositePlayer(){
        return playerInfos[1-turnPlayer];
    }
    public PlayerInfo playerBySession(Session session){
        if(playerInfos[0].session == session){
            return playerInfos[0];
        }else {
            return playerInfos[1];
        }
    }
    public PlayerInfo anotherPlayerBySession(Session session){
        if(playerInfos[0].session == session){
            return playerInfos[1];
        }else {
            return playerInfos[0];
        }
    }

    // region effect
    public boolean addEvent(Card card,EventType type){
        EventType oldType = events.get(card);
        if(oldType != null){
//            msg(card.getNameWithOwner() + "已经被" + oldType.getName() + "，无法再被" + type.getName());
            return false;
        }
//        msg(card.getNameWithOwner() + "的" + type.getName() + "状态已加入队列");
        events.put(card,type);
        return true;
    }
    public void useAreaCardEffectBatch(List<AreaCard> cards, EffectTiming timing){
        List<GameObj> gameObjs = cards.stream().map(p -> (GameObj) p).toList();
        tempEffectBatch(gameObjs,timing);
        startEffect();
    }
    public void useAreaCardEffectBatch(List<AreaCard> cards, EffectTiming timing,Object param){
        List<GameObj> gameObjs = cards.stream().map(p -> (GameObj) p).toList();
        tempEffectBatch(gameObjs,timing,param);
        startEffect();
    }
    public void useEffectBatch(List<GameObj> objs, EffectTiming timing){
        tempEffectBatch(objs,timing);
        startEffect();
    }

    public void tempEffectBatch(List<GameObj> objs, EffectTiming timing,Object param){
        objs.forEach(obj -> obj.tempEffects(timing,param));
    }
    public void tempEffectBatch(List<GameObj> objs, EffectTiming timing){
        objs.forEach(obj -> obj.tempEffects(timing));
    }
    public void tempCardEffectBatch(List<Card> objs, EffectTiming timing){
        objs.forEach(obj -> obj.tempEffects(timing));
    }
    public void tempCardEffectBatch(List<Card> objs, EffectTiming timing, Object param) {
        objs.forEach(obj -> obj.tempEffects(timing,param));
    }

    public void tempAreaCardEffectBatch(List<AreaCard> objs, EffectTiming timing){
        objs.forEach(obj -> obj.tempEffects(timing));
    }
    public void tempAreaCardEffectBatch(List<AreaCard> objs, EffectTiming timing,Object param){
        objs.forEach(obj -> obj.tempEffects(timing,param));
    }
    public void tempEffect(Effect.EffectInstance instance){
        Effect effect = instance.getEffect();
        // 入队（尾部加入），保证 FIFO
        effectInstances.offer(instance);
//        msg(effect.getOwnerObj().getNameWithOwner()+"的【"+effect.getTiming().getName()+"】效果已加入队列" +
//            "（队列现在有" + effectInstances.size() + "个效果）");
    }

    // 结算效果
    public void startEffect(){

        if(inSettle)return;
        inSettle = true;
//        msg("——————开始结算——————");

        consumeEffectChain(chainDeep);
        sweepDeadFollows();
        // 双方战场都空了：触发主战者的“双方战场都没有随从时”效果（召唤出来的随从可能再引发连锁）
        if (!gameset && boardsCleared()) {
            for (PlayerInfo p : playerInfos) {
                if (p != null && !p.getLeader().getEffects(EffectTiming.WhenBoardsCleared).isEmpty())
                    p.getLeader().useEffects(EffectTiming.WhenBoardsCleared);
            }
            consumeEffectChain(chainDeep);
            sweepDeadFollows();
        }
        // 计算主战者死亡状况
        measureLeader();
        inSettle = false;
    }
    /**
     * 结算收尾：连锁被截断（超过 chainDeep 层或 canChain=false）时，最后一轮里新产生的破坏事件会被清空，
     * 导致生命值≤0 的随从留在场上（显示负血）。这里把场上生命值≤0 的随从直接送入墓地，不再触发任何效果。
     * “无法破坏”的随从按原规则保留。
     */
    boolean boardsCleared() {
        for (PlayerInfo p : playerInfos) {
            if (p == null || p.getLeader() == null) return false;
            if (p.getArea().stream().anyMatch(a -> a instanceof FollowCard)) return false;
        }
        return true;
    }

    void sweepDeadFollows(){
        List<FollowCard> dead = new ArrayList<>();
        for (PlayerInfo p : playerInfos) {
            if (p == null) continue;
            p.getArea().forEach(areaCard -> {
                if (areaCard instanceof FollowCard f && f.getHp() <= 0) dead.add(f);// 【无法破坏】只防效果破坏，生命归零照样死亡
            });
        }
        if (dead.isEmpty()) return;
        dead.forEach(f -> {
            msg(f.getNameWithOwner() + "生命值归零，直接送入墓地");
            f.death();
        });
        // 本次死亡结算后不触发任何效果
        effectInstances.clear();
        events.clear();
        incommingDamages.clear();
    }

    public void consumeEffectChain(int deep){
//        msg("——————开始触发事件——————");
        measureFollows();
//        msg("——————开始触发效果——————");
        consumeEffect();
//        msg("——————停止触发效果——————");

        if(hasEvent()){
            if(!canChain || deep==0){
                msg("停止连锁！本次死亡结算后不触发任何效果");
                measureFollows();
                effectInstances.clear();
                events.clear();
                return;
            }
//            msg("——————事件连锁（"+deep+"）——————");
            consumeEffectChain(deep - 1);
        }
    }
    /** 单次结算最多处理的效果数，防止卡牌效果互相触发形成死循环把服务器拖垮 */
    private static final int MAX_EFFECTS_PER_SETTLE = 1000;

    public void consumeEffect(){
        // 按队列（FIFO）依次处理效果实例，处理过程中若有新效果加入队列则继续处理
        int processed = 0;
        while(!effectInstances.isEmpty()){
            if (++processed > MAX_EFFECTS_PER_SETTLE) {
                msg("效果连锁次数过多，已强制停止结算！");
                log.warn("效果连锁超过{}次，强制清空队列 room={}", MAX_EFFECTS_PER_SETTLE, room);
                effectInstances.clear();
                break;
            }
            Effect.EffectInstance instance = effectInstances.poll();
            try{
                instance.consume();
            }catch (RuntimeException e){
                // 如果是游戏结束异常，需要重新抛出
                if("Game Set".equals(e.getMessage())){
                    throw e;
                }
                e.printStackTrace();
            }catch (Exception e){
                e.printStackTrace();
            }
        }
    }
    // endregion effect


    // region event

    public void transform(Card fromCard, Card toCard){
        msg(fromCard.getNameWithOwnerWithPlace()+ "变身成了" + toCard.getId());
        toCard.addHistory("把" + fromCard.getName() + "变成了它", "由" + fromCard.getName() + "变身而来");
        if(fromCard.atArea()){
            if(fromCard.hasKeyword("魔法免疫")){
                fromCard.getInfo().msg(fromCard.getNameWithOwner() + "免疫了本次变身！");
                return;
            }
            if(fromCard.hasKeyword("魔法护盾")){
                fromCard.getInfo().msg(fromCard.getNameWithOwner() + "的魔法护盾抵消了本次变身！");
                fromCard.removeKeyword("魔法护盾");
                return;
            }
            List<AreaCard> area = fromCard.ownerPlayer().getArea();
            int index = area.indexOf(fromCard);
            area.remove(index);
            fromCard.useEffects(EffectTiming.WhenNoLongerAtArea);
            // 要变成随从
            if (toCard instanceof AreaCard areaCard) {
                area.add(index, areaCard);
                areaCard.useEffects(EffectTiming.WhenAtArea);
            } else {
                msg(toCard.getNameWithOwner()+ "无法留在战场而被除外！");
                exile(toCard);
            }

        }else {
            List<Card> where = fromCard.where();
            if (where == null) {
                // 目标已经不在任何区域（例如选定后被破坏/除外），变身落空；原来这里会空指针
                msg(fromCard.getNameWithOwner() + "已经不在了，变身落空");
                return;
            }
            int index = where.indexOf(fromCard);
            where.remove(index);
            where.add(index,toCard);
        }
    }
    public void exile(Card card){
        if (card == null) return; // 随机目标不存在时落空
        exile(List.of(card));
    }
    public void exile(List<Card> cards){
        if(cards.isEmpty())return;
        msg(cards.stream().map(Card::getNameWithOwner).collect(Collectors.joining("、"))+ "从游戏中除外！");
        cards.forEach(card ->{
            if(card.where()==null)return;


            // 场上卡除外时，有机会发动离场时效果
            if (card.atArea() && card instanceof AreaCard areaCard){
                if(areaCard.hasKeyword("魔法免疫")){
                    areaCard.getInfo().msg(areaCard.getNameWithOwner() + "免疫了本次除外！");
                    return;
                }
                if(areaCard.hasKeyword("魔法护盾")){
                    areaCard.getInfo().msg(areaCard.getNameWithOwner() + "的魔法护盾抵消了本次除外！");
                    areaCard.removeKeyword("魔法护盾");
                    return;
                }
                card.removeWhenAtArea();
                card.tempEffects(EffectTiming.Leaving);
                // 场上随从除外时，装备也除外
                if(card instanceof FollowCard followCard && followCard.equipped())
                    exile(followCard.getEquipment());
            }else
                card.removeWhenNotAtArea();


            card.tempEffects(EffectTiming.Exile);
            if(card.hasKeyword("恶魔转生")){
                List<Card> totalCard = new ArrayList<>();
                totalCard.addAll(thisPlayer().getHand().stream()
                    .filter(c -> c instanceof FollowCard f
                        && !f.hasKeyword("恶魔转生")).toList());
                totalCard.addAll(thisPlayer().getArea().stream()
                    .filter(c -> c instanceof FollowCard f
                        && !f.hasKeyword("恶魔转生")).toList());
                totalCard.addAll(thisPlayer().getGraveyard().stream()
                    .filter(c -> c instanceof FollowCard f
                        && !f.hasKeyword("恶魔转生")).toList());
                totalCard.addAll(thisPlayer().getDeck().stream()
                    .filter(c -> c instanceof FollowCard f
                        && !f.hasKeyword("恶魔转生")).toList());
                totalCard.addAll(oppositePlayer().getHand().stream()
                    .filter(c -> c instanceof FollowCard f
                        && !f.hasKeyword("恶魔转生")).toList());
                totalCard.addAll(oppositePlayer().getArea().stream()
                    .filter(c -> c instanceof FollowCard f
                        && !f.hasKeyword("恶魔转生")).toList());
                totalCard.addAll(oppositePlayer().getGraveyard().stream()
                    .filter(c -> c instanceof FollowCard f
                        && !f.hasKeyword("恶魔转生")).toList());
                totalCard.addAll(oppositePlayer().getDeck().stream()
                    .filter(c -> c instanceof FollowCard f
                        && !f.hasKeyword("恶魔转生")).toList());

                if(totalCard.isEmpty()){
                    msg("游戏中只剩下恶魔牌，"+card.getNameWithOwner()+"已经无法转生");
                    return;
                }
                Card luckyCard = Lists.randOf(totalCard);

                Card newCard = card.createCard(card.getClass());
                transform(luckyCard,newCard);
            }
        });
        startEffect();
    }
    public void damageMulti(GameObj from,List<GameObj> objs, int damage){
        List<Damage> damages = objs.stream().map(obj -> new Damage(from, obj, damage)).toList();
        new DamageMulti(this,damages).apply();
    }
    public void damageAttacking(FollowCard from, GameObj to){
        if(to instanceof FollowCard && !from.hasKeyword("远程") && !((FollowCard) to).hasKeyword("眩晕"))
            new DamageMulti(this,List.of(new Damage(from,to), new Damage(to,from))).apply();
        else
            new DamageMulti(this,List.of(new Damage(from,to))).apply();
    }
    // region 卡牌历史的“来源”：正在结算的卡/效果/攻击者，用于“XX使其+2/+2”
    private final transient java.util.ArrayDeque<GameObj> historySources = new java.util.ArrayDeque<>();

    public void pushSource(GameObj src) {
        if (src != null) historySources.push(src);
    }

    public void popSource(GameObj src) {
        if (src != null && !historySources.isEmpty()) historySources.pop();
    }

    public GameObj currentSource() {
        return historySources.peek();
    }
    // endregion

    public void damageEffect(GameObj from,GameObj to, int damage){
        if (to == null) return; // 没有可选目标（如敌方场上无随从）时，伤害直接落空
        new DamageMulti(this,List.of(new Damage(from,to,damage))).apply();
    }

    // endregion event

    public List<AreaCard> getAreaCardsCopy(){
        List<AreaCard> _result = new ArrayList<>();
        _result.addAll(thisPlayer().getArea());
        _result.addAll(oppositePlayer().getArea());
        return _result;
    }
    public List<GameObj> getTargetableGameObj(){
        List<GameObj> _result = new ArrayList<>();
        _result.addAll(thisPlayer().getAreaFollows());
        _result.addAll(oppositePlayer().getAreaFollows());
        _result.add(thisPlayer().getLeader());
        _result.add(oppositePlayer().getLeader());
        return _result;
    }
    public List<AreaCard> getAreaFollowsCopy(){
        List<AreaCard> _result = new ArrayList<>();
        _result.addAll(thisPlayer().getAreaFollows());
        _result.addAll(oppositePlayer().getAreaFollows());
        return _result;
    }
    public List<GameObj> getAreaFollowsAsGameObj(){
        List<GameObj> _result = new ArrayList<>();
        _result.addAll(thisPlayer().getAreaFollows());
        _result.addAll(oppositePlayer().getAreaFollows());
        return _result;
    }

    // region turn
    /*
     * ======================== 对局 / 回合流程总览 ========================
     * 1. 匹配成功 → zeroTurn / zeroTurnWithDecks：设置双方会话、主战者、洗牌，各抽 3 张，
     *    发送 "swap" 让双方选择要换掉的手牌（此时双方 step = -1，表示还在换牌阶段）。
     * 2. GameHandler.swap：玩家换牌后 step = 0；双方都为 0 时调用 beginGame（发动“游戏开始时”效果、
     *    通知前端 "swapOver"），再创建房间计时器并 startTurn 开始第一回合（先手固定为 playerInfos[0]）。
     * 3. startTurn：PP+1 回满、回合开始效果、抽牌、启动超时计时（rope），推送 yourTurn / enemyTurn。
     * 4. 回合结束有两条路：
     *    - 玩家点击结束 / AI 行动完毕 → endTurnOfCommand（取消计时，正常绳子）
     *    - 超时 → onRopeTimeout → endTurnOfTimeout（该玩家下回合改用短绳子）
     *    两者都进入 endTurn：回合结束效果 → 切换行动方（或追加回合）→ startTurn。
     * 5. 任意时刻主战者血量归零 / 投降 / 断线 → gameset：结算、释放房间、抛出 "Game Set" 终止调用栈。
     *
     * 并发约定：以上所有步骤都在 synchronized(this) 下执行（玩家指令在 ApiServerEndpoint 加锁，
     * 计时器在 onRopeTimeout 加锁，建房在 MatchHandler 加锁），同一局在同一时刻只有一个线程在改状态。
     * ===================================================================
     */

    /** 双方换牌完成后调用：重置先手主战者技能，发动双方“游戏开始时”效果，通知前端关闭换牌窗口 */
    public void beginGame(){
        Leader leader = thisPlayer().getLeader();
        leader.setCanUseSkill(true);
        leader.useEffects(EffectTiming.BeginGame);

        Leader enemyLeader = oppositePlayer().getLeader();
        enemyLeader.useEffects(EffectTiming.BeginGame);

        Msg.send(thisPlayer().getSession(),"swapOver","");
        Msg.send(oppositePlayer().getSession(),"swapOver","");

    }
    /** 换牌限时（秒）：超时未确认的玩家视为不换牌。原来没有限时，一方不点确认对局就永远卡在换牌阶段 */
    public static final int SWAP_TIMEOUT_SECONDS = 45;
    private transient boolean started = false;// 是否已经开局（双方换牌完成），防止重复开局

    /**
     * 双方都完成换牌（step==0）时开局：beginGame → 确保房间计时器存在 → startTurn。
     * 必须在持有本对象锁时调用。返回是否已开局。
     */
    public boolean startIfBothSwapped(){
        if (started || gameset) return started;
        if (playerInfos[0].getStep() < 0 || playerInfos[1].getStep() < 0) return false;
        started = true;
        msg("双方均交换完成，游戏开始！由【"+thisPlayer().getName()+"】先攻。");
        beginGame();
        // 房间计时器：弥留之国在建房时已经放好了，这里只在缺失时创建
        roomSchedule.computeIfAbsent(getRoom(), r -> java.util.concurrent.Executors.newScheduledThreadPool(1));
        startTurn();
        return true;
    }

    /** 安排换牌超时任务 */
    private void scheduleSwapTimeout(){
        ScheduledExecutorService scheduler =
            roomSchedule.computeIfAbsent(getRoom(), r -> java.util.concurrent.Executors.newScheduledThreadPool(1));
        final int resetToken = resetCount;
        scheduler.schedule(() -> {
            synchronized (this) {
                if (gameset || started || resetToken != resetCount) return;
                try {
                    for (PlayerInfo p : playerInfos) {
                        if (p.getStep() < 0) {
                            p.setStep(0);
                            msg(p.getName() + "换牌超时，保留初始手牌");
                        }
                    }
                    startIfBothSwapped();
                } catch (RuntimeException e) {
                    if (!"Game Set".equals(e.getMessage())) log.error("换牌超时处理异常 room={}", room, e);
                }
            }
        }, SWAP_TIMEOUT_SECONDS, TimeUnit.SECONDS);
    }

    /** 第 0 回合（发牌+换牌），卡组取自玩家当前选择的卡组 */
    public void zeroTurn(Session u0, Session u1){
        zeroTurnWithDecks(u0, userDecks.get(u0), userNames.get(u0),
            u1, userDecks.get(u1), userNames.get(u1));
    }

    /** 第 0 回合：u0 为先手（playerInfos[0]），u1 为后手；AI 对局中 u1 为 null */
    public void zeroTurnWithDecks(Session u0, PlayerDeck deck0, String name0,
                                  Session u1, PlayerDeck deck1, String name1){

        Objects.requireNonNull(deck0, "Deck for first player is missing");
        Objects.requireNonNull(deck1, "Deck for second player is missing");
        initialSessions = new Session[]{u0, u1};
        initialDecks = new PlayerDeck[]{deck0, deck1};
        initialNames = new String[]{name0, name1};

        // 初始化对战统计
        battleStartTime = System.currentTimeMillis();
        totalTurns = 0;
        battleLog.clear();
        if (aiInitialDeckCodes != null && !aiInitialDeckCodes.isEmpty()) {
            battleMode = "borderland";
            addBattleLog("对战模式：弥留之国 - AI对战");
        } else if (room != null && room.startsWith("borderland-")) {
            battleMode = "borderland";
            addBattleLog("对战模式：弥留之国 - PVP");
        } else if (room != null && room.startsWith("practice-")) {
            battleMode = "practice";
            addBattleLog("对战模式：练习（AI）");
        } else {
            battleMode = "normal";
            addBattleLog("对战模式：常规匹配");
        }

        PlayerInfo p0 = thisPlayer();
        p0.setSession(u0);
        p0.setName(name0 != null ? name0 : "Player A");
        p0.setDeckName(deck0.getDeckName());
        // 为玩家1随机分配英雄技能
        Class<? extends Leader> skill0 = LeaderSkillFactory.getRandomSkill();
        p0.setLeader(createLeader(skill0, 0));
        p0.setDeck(deck0.getActiveDeckInstance(0, this));
        Collections.shuffle(p0.getDeck());

        PlayerInfo p1 = oppositePlayer();
        p1.setSession(u1);
        p1.setName(name1 != null ? name1 : "Player B");
        p1.setDeckName(deck1.getDeckName());
        // 为玩家2随机分配英雄技能
        Class<? extends Leader> skill1 = LeaderSkillFactory.getRandomSkill();
        p1.setLeader(createLeader(skill1, 1));
        p1.setDeck(deck1.getActiveDeckInstance(1, this));
        Collections.shuffle(p1.getDeck());

        p0.getLeader().init();
        p1.getLeader().init();

        addBattleLog(String.format("%s 使用 %s", p0.getName(), p0.getLeader().getName()));
        addBattleLog(String.format("%s 使用 %s", p1.getName(), p1.getLeader().getName()));

        p0.draw(3);
        p1.draw(3);
        started = false;
        msg("游戏开始，请在" + SWAP_TIMEOUT_SECONDS + "秒内选择要交换的手牌");
        scheduleSwapTimeout();
        Msg.send(p0.getSession(),"swap",p0.getHand());
        Msg.send(p1.getSession(),"swap",p1.getHand());
    }

    /**
     * 创建 Leader 实例
     */
    private Leader createLeader(Class<? extends Leader> leaderClass, int owner) {
        try {
            Leader leader = leaderClass.getDeclaredConstructor().newInstance();
            leader.setOwner(owner);
            leader.setInfo(this);
            return leader;
        } catch (Exception e) {
            throw new RuntimeException("Failed to create leader: " + leaderClass.getName(), e);
        }
    }


    /**
     * 回合开始（回合控制的核心入口之一）。
     * <p>
     * 流程：回合数+1 → 清空本回合出牌计数 → PP 上限+1 并回满 → 回合开始效果(beforeTurn) → 抽 1 张
     * → 安排“回合超时”计时任务(rope) → 推送棋盘并通知双方谁的回合 → 若当前玩家是 AI，交给 AI 行动。
     * <p>
     * 线程模型：所有改动对局状态的入口（玩家指令、超时任务、AI）都必须持有本对象的锁（synchronized(info)），
     * 玩家指令在 ApiServerEndpoint 里加锁，超时任务在 {@link #onRopeTimeout(int)} 里加锁。
     * startTurn 只会在已持锁的调用链中执行。
     */
    public void startTurn(){
        if (gameset) return;
        totalTurns++; // 增加回合计数
        thisPlayer().clearCount(PLAY_NUM);
        thisPlayer().getPlayedCard().clear();
        PlayerInfo turnPlayer = thisPlayer();
        turnPlayer.drawLocked = turnPlayer.noDrawTurns > 0;
        if(turnPlayer.drawLocked){
            turnPlayer.noDrawTurns--;
            msg(turnPlayer.getName()+"受病态生长影响：本回合PP上限不增长、无法抽牌（还剩"+turnPlayer.noDrawTurns+"回合）");
        }else if(turnPlayer.ppMax<turnPlayer.getPpLimit()){
            turnPlayer.ppMax++;
        }
        thisPlayer().ppNum = thisPlayer().ppMax;
        String turnMsg = "第" + turn + "回合：" + thisPlayer().getName()+"的回合，有" + thisPlayer().ppNum + "pp";
        msg(turnMsg);// msg() 会同时写入对战日志
        beforeTurn();
        thisPlayer().draw(1);
        // 回合开始抽牌引发的效果（谷物箱这类“抽到时自动施放”等）马上结算。
        // 原来要等玩家下一个操作才顺带结算，看起来像没有触发
        startEffect();
        if (gameset) return;

        ScheduledExecutorService scheduler = roomSchedule.get(getRoom());
        if (scheduler == null) {
            log.error("roomSchedule为null! room={}, roomSchedule keys={}", getRoom(), roomSchedule.keySet());
            // 尝试重新初始化
            scheduler = java.util.concurrent.Executors.newScheduledThreadPool(1);
            roomSchedule.put(getRoom(), scheduler);
            log.info("已重新初始化roomSchedule for room={}", getRoom());
        }

        // 从配置中获取超时时间：上回合超时的玩家这回合只有“短绳子”
        GameConfig config = SpringContext.getBean(GameConfig.class);
        int timeoutSeconds = thisPlayer().isShortRope() ? config.getShortRopeSeconds() : config.getTurnTimeoutSeconds();

        // 每个回合发一个新令牌，超时任务只对“自己那个回合”有效。
        // 这样即使旧的超时任务已经开始执行、正在等锁，拿到锁后发现令牌过期也会直接放弃，
        // 不会出现“玩家刚点结束回合，超时任务又结束一次，把对手的回合也跳过”的问题。
        final int token = ++ropeToken;
        rope = scheduler.schedule(() -> onRopeTimeout(token), timeoutSeconds, TimeUnit.SECONDS);
        msg("倒计时" + timeoutSeconds + "秒！");
        pushInfo();
        msgToThisPlayer("请出牌！");
        msgToOppositePlayer("等待对手出牌......");
        Msg.send(thisPlayer().getSession(),"yourTurn",timeoutSeconds);
        Msg.send(oppositePlayer().getSession(),"enemyTurn","");

        // AI 回合：同步执行 AI 行动（仍在当前线程、当前锁内），AI 行动完会调用 endTurnOfCommand
        AiRegistry.onTurnStart(this);
    }

    /**
     * 回合超时任务的入口，运行在房间计时器线程上。
     * 先拿锁，再校验对局没结束、令牌仍是当前回合的，才真正结束回合。
     */
    void onRopeTimeout(int token){
        synchronized (this) {
            if (gameset || token != ropeToken) return;
            try {
                endTurnOfTimeout();
            } catch (RuntimeException e) {
                // "Game Set" 是 gameset() 用来跳出调用栈的，属于正常结束
                if (!"Game Set".equals(e.getMessage())) {
                    log.error("回合超时处理异常 room={}", room, e);
                }
            }
        }
    }

    /** 超时结束回合：该玩家下回合改用短绳子 */
    public void endTurnOfTimeout(){
        thisPlayer().setShortRope(true);
        endTurn();
    }

    /** 主动结束回合（玩家点“结束回合”或 AI 行动完毕）：恢复正常绳子，取消本回合的超时任务 */
    public void endTurnOfCommand(){
        thisPlayer().setShortRope(false);
        if (rope != null) rope.cancel(false);
        endTurn();
    }

    /**
     * 结束当前回合并切换到下一回合。
     * <p>
     * 1. 自动完成未选择的“发现”；2. 回合结束效果(afterTurn)；
     * 3. 有追加回合则同一玩家再来一回合，否则交换行动方（后手玩家结束时 turn+1，即双方各行动一次算一个“回合”）；
     * 4. 调用 startTurn 开始下一回合。
     */
    public void endTurn(){
        if (gameset) return;
        ropeToken++;// 本回合已结束，让还没执行的超时任务失效
        final int resetBefore = resetCount;
        thisPlayer().autoDiscover();
        msg(thisPlayer().getName()+"的回合结束");
        try {
            afterTurn();
        }catch (RuntimeException e){
            // 回合结束效果把某方打死时 gameset() 会抛 "Game Set"，必须继续往外抛，
            // 原来这里把它吞掉了，导致游戏已经结束却还会继续 startTurn
            if ("Game Set".equals(e.getMessage())) throw e;
            log.error("回合结束效果异常 room={}", room, e);
        }

        // 回合结束效果触发了重启游戏：新对局从换牌开始，不再切换回合。
        // 原来用“当前玩家 step==-1”判断，AI 先手时 AI 的 step 是 0，会在玩家还没换牌时直接开回合
        if(resetCount != resetBefore)return;
        // 是否有追加回合
        if(moreTurn>0){
            moreTurn--;
        }else {
            turn += turnPlayer;// 如果是玩家1（后手）结束回合就加回合数
            turnPlayer = 1 ^ turnPlayer;
        }
        msg("——————————");

        startTurn();
    }

    /**
     * 回合开始时的效果结算（在 startTurn 中、抽牌之前调用）：
     * 对手场上卡发动“敌方回合开始”并清除眩晕/冻结；己方场上卡发动“回合开始”、驻场回合+1、攻击次数清零、
     * 护符倒数-1；牌堆中的瞬召卡检查；主战者技能重置；双方主战者与手牌的回合开始效果。
     */
    public void beforeTurn(){


        // 场上随从驻场回合+1、攻击次数清零
        // 发动回合开始效果
        // 场上护符倒数-1
        oppositePlayer().getAreaCopy().forEach(enemyAreaCard -> {
            if(!enemyAreaCard.atArea())return;

            enemyAreaCard.useEffects(EffectTiming.EnemyBeginTurn);
            if(!enemyAreaCard.atArea())return;


            if(enemyAreaCard instanceof FollowCard followCard && followCard.equipped()){
                EquipmentCard equipment = followCard.getEquipment();
                equipment.useEffects(EffectTiming.EnemyBeginTurn);
            }

            if(enemyAreaCard instanceof FollowCard followCard){
                followCard.setTurnAttack(0);
                followCard.removeKeyword("眩晕");
                followCard.removeKeyword("冻结");
//                followCard.removeKeywordAll("格挡");
            }
        });
        thisPlayer().getAreaCopy().forEach(areaCard -> {
            if(!areaCard.atArea())return;

            areaCard.useEffects(EffectTiming.BeginTurn);
            if(!areaCard.atArea())return;


            if(areaCard instanceof FollowCard followCard && followCard.equipped()){
                EquipmentCard equipment = followCard.getEquipment();
                equipment.useEffects(EffectTiming.BeginTurn);
            }
            if(!areaCard.atArea())return;

            if(areaCard instanceof FollowCard followCard){
                int turnAgePlus = followCard.getTurnAge() + 1;
                followCard.setTurnAge(turnAgePlus);
                followCard.setTurnAttack(0);
            }

            if(areaCard instanceof AmuletCard amuletCard){
                int countDown = amuletCard.getCountDown();
                if(countDown > 0){
                    amuletCard.countDown();
                }
            }
        });

        // 查找牌堆是否有瞬召卡牌，同名字卡牌各取一张
        Map<String, GameObj> nameCard =
            thisPlayer().getDeck().stream().collect(Collectors.toMap(Card::getName, o -> o, (a,b)->a));

        // 瞬召卡牌
        useEffectBatch(new ArrayList<>(nameCard.values()),EffectTiming.InvocationBegin);

        // 主战者技能重置、发动主战者效果和手牌效果
        Leader leader = thisPlayer().getLeader();
        leader.setCanUseSkill(true);
        leader.useEffects(EffectTiming.BeginTurn);
        thisPlayer().getHandCopy().forEach(card -> card.useEffects(EffectTiming.BeginTurnAtHand));

        Leader enemyLeader = oppositePlayer().getLeader();
        enemyLeader.useEffects(EffectTiming.EnemyBeginTurn);
        oppositePlayer().getHandCopy().forEach(card -> card.useEffects(EffectTiming.EnemyBeginTurnAtHand));
    }
    /**
     * 回合结束时的效果结算（在 endTurn 中调用）：
     * 中毒伤害 → 双方场上卡的回合结束效果 → 丢弃手牌中的“虚无”卡 → 瞬召检查 → 主战者回合结束效果和临时效果过期。
     * 这里可能把某一方打死并触发 gameset。
     */
    public void afterTurn(){
        // 对手中毒效果
        final Integer poison = oppositePlayer().getCount(POISON);
        if(poison>0){
            msg(oppositePlayer().getLeader().getNameWithOwner() + "受到"+poison+"点中毒伤害");
            damageEffect(thisPlayer().getLeader(), oppositePlayer().getLeader(), poison);
            oppositePlayer().count(POISON,-1);
        }

        oppositePlayer().getAreaCopy().forEach(areaCard -> {
            if(areaCard instanceof FollowCard followCard && followCard.hasKeyword("中毒")){
                final int poison1 = followCard.countKeyword("中毒");
                msg(followCard.getNameWithOwner() + "受到"+poison1+"点中毒伤害");
                damageEffect(followCard, followCard, poison1);
            }
        });

        // 发动回合结束效果
        oppositePlayer().getAreaCopy().forEach(areaCard -> {
            if(!areaCard.atArea())return;

            areaCard.useEffects(EffectTiming.EnemyEndTurn);
            if(!areaCard.atArea())return;


            if(areaCard instanceof FollowCard followCard && followCard.equipped()){
                EquipmentCard equipment = followCard.getEquipment();
                equipment.useEffects(EffectTiming.EnemyEndTurn);
            }
        });
        thisPlayer().getAreaCopy().forEach(areaCard -> {
            if(!areaCard.atArea())return;

            areaCard.useEffects(EffectTiming.EndTurn);
            if(!areaCard.atArea())return;


            if(areaCard instanceof FollowCard followCard && followCard.equipped()){
                EquipmentCard equipment = followCard.getEquipment();
                equipment.useEffects(EffectTiming.EndTurn);
            }
        });
        thisPlayer().getHandCopy().forEach(card -> {
           if(card.hasKeyword("虚无")){
               thisPlayer().abandon(card);
           }
        });

        // 查找牌堆是否有瞬召卡牌，同名字卡牌各取一张
        Map<String, GameObj> nameCard =
            thisPlayer().getDeck().stream().collect(Collectors.toMap(Card::getName, o -> o, (a,b)->a));

        // 瞬召卡牌
        useEffectBatch(new ArrayList<>(nameCard.values()),EffectTiming.InvocationEnd);

        // 发动主战者效果
        Leader leader = thisPlayer().getLeader();
        leader.useEffects(EffectTiming.EndTurn);
        leader.expireEffect();
        thisPlayer().getHandCopy().forEach(card -> card.useEffects(EffectTiming.EndTurnAtHand));
        thisPlayer().setHandPlayable(card -> true);

        Leader enemyLeader = oppositePlayer().getLeader();
        enemyLeader.useEffects(EffectTiming.EnemyEndTurn);
        enemyLeader.expireEffect();
        oppositePlayer().getHandCopy().forEach(card -> card.useEffects(EffectTiming.EnemyEndTurnAtHand));
    }

    public void addMoreTurn(){
        moreTurn++;
    }

    /**
     * 保存对战记录到数据库
     */
    private void saveBattleRecord(PlayerInfo winner, PlayerInfo loser, long duration) {
        try {
            org.example.user.mapper.BattleRecordMapper battleRecordMapper =
                org.example.system.util.SpringContext.getBean(org.example.user.mapper.BattleRecordMapper.class);

            org.example.user.entity.BattleRecord record = new org.example.user.entity.BattleRecord();

            // 设置胜负双方ID
            Session winnerSession = winner.getSession();
            Session loserSession = loser != null ? loser.getSession() : null;

            Long winnerId = winnerSession != null ? sessionUserIds.get(winnerSession) : null;
            Long loserId = loserSession != null ? sessionUserIds.get(loserSession) : null;

            record.setWinnerId(winnerId);
            record.setLoserId(loserId);
            record.setMode(battleMode != null ? battleMode : "normal");

            // 设置卡组信息
            List<String> winnerDeckCodes = winner.getDeck().stream()
                .map(Card::getClass)
                .map(Class::getSimpleName)
                .collect(Collectors.toList());
            record.setWinnerDeck(String.join(",", winnerDeckCodes));
            record.setWinnerLeader(winner.getLeader().getName());

            if (loser != null) {
                List<String> loserDeckCodes = loser.getDeck().stream()
                    .map(Card::getClass)
                    .map(Class::getSimpleName)
                    .collect(Collectors.toList());
                record.setLoserDeck(String.join(",", loserDeckCodes));
                record.setLoserLeader(loser.getLeader().getName());
            }

            // 设置对战统计
            record.setDuration((int) duration);
            record.setTotalTurns(totalTurns);
            record.setEndReason(endReason != null ? endReason : "hp_zero");

            // 设置对战详情（保存所有日志）
            String detailsLog = String.join("\n", battleLog);
            record.setBattleDetails(detailsLog);

            record.setCreatedAt(java.time.OffsetDateTime.now());

            battleRecordMapper.insert(record);

            log.info("对战记录已保存: 胜者={}, 败者={}, 模式={}, 时长={}秒, 回合数={}",
                winnerId, loserId, record.getMode(), duration, totalTurns);
        } catch (Exception e) {
            log.error("保存对战记录异常", e);
        }
    }
    
    /**
     * 广播战斗记录给所有在线玩家
     */
    private void broadcastBattleLog(BorderlandBattleLog battleLog) {
        java.util.Map<String, Object> data = new java.util.HashMap<>();
        data.put("type", battleLog.getEventType());
        data.put("player1", battleLog.getPlayer1Name());
        data.put("player2", battleLog.getPlayer2Name());
        data.put("winner", battleLog.getWinnerName());
        data.put("timestamp", battleLog.getTimestamp().toString());
        data.put("punishmentSeconds", battleLog.getPunishmentSeconds());
        
        // 广播给所有玩家
        for (Session session : userNames.keySet()) {
            try {
                Msg.send(session, "borderland-battle-log", data);
            } catch (Exception e) {
                log.warn("Failed to broadcast battle log to session", e);
            }
        }
    }
    // endregion turn
}
