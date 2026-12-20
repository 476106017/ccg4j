package org.example.game;

import org.example.card.Card;
import org.example.card.ccg.neutral.ThePlayer;
import org.example.card.ccg.shaman.follow.Shiva;
import org.example.card.ccg.neutral.follow.MjerrabaineOmenOfOne;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/**
 * 回归测试：卡牌效果互相触发不能形成死循环。
 * 实测中两名玩家对局出现【湿婆】“我方洗入牌堆时 → 洗入湿婆 → 再次触发”的无限连锁，服务器日志一局涨到 7GB。
 */
class CardLoopRegressionTest {

    private GameInfo newGame(List<Class<? extends Card>> deck0, List<Class<? extends Card>> deck1) {
        GameInfo info = new GameInfo("test-room");
        PlayerDeck d0 = new PlayerDeck();
        d0.setLeaderClass(ThePlayer.class);
        d0.setActiveDeck(new ArrayList<>(deck0.stream().map(Class::getName).toList()));
        PlayerDeck d1 = new PlayerDeck();
        d1.setLeaderClass(ThePlayer.class);
        d1.setActiveDeck(new ArrayList<>(deck1.stream().map(Class::getName).toList()));
        info.zeroTurnWithDecks(null, d0, "A", null, d1, "B");
        info.getPlayerInfos()[0].setStep(0);
        info.getPlayerInfos()[1].setStep(0);
        return info;
    }

    private static List<Class<? extends Card>> repeat(Class<? extends Card> c, int n) {
        List<Class<? extends Card>> l = new ArrayList<>();
        for (int i = 0; i < n; i++) l.add(c);
        return l;
    }

    @Test
    void shivaShuffleDoesNotLoopForever() {
        GameInfo info = newGame(repeat(Shiva.class, 30), repeat(MjerrabaineOmenOfOne.class, 30));
        PlayerInfo me = info.getPlayerInfos()[0];
        PlayerInfo enemy = info.getPlayerInfos()[1];
        // 双方场上放随从：我方两只湿婆（会互相触发），对方若干随从
        me.summon(me.getLeader().createCard(Shiva.class));
        me.summon(me.getLeader().createCard(Shiva.class));
        for (int i = 0; i < 3; i++) enemy.summon(enemy.getLeader().createCard(MjerrabaineOmenOfOne.class));
        info.startEffect();

        long t0 = System.currentTimeMillis();
        Card handCard = me.getHand().get(0);
        me.backToDeck(handCard);
        info.startEffect();
        long ms = System.currentTimeMillis() - t0;

        assertTrue(ms < 5000, "结算耗时过长，疑似死循环: " + ms + "ms");
        assertTrue(info.getEffectInstances().isEmpty(), "效果队列应已清空");
        // 每只湿婆每回合只触发一次，日志条数应当有限
        long shivaTriggers = info.getBattleLog().stream().filter(l -> l.contains("湿婆创造了湿婆")).count();
        assertTrue(shivaTriggers > 0 && shivaTriggers <= 10, "湿婆触发次数=" + shivaTriggers);
    }
}
