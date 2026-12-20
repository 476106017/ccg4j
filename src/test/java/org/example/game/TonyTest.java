package org.example.game;

import org.example.card.Card;
import org.example.card.FollowCard;
import org.example.card.ccg.festival.follow.dbzwtn;
import org.example.card.ccg.neutral.ThePlayer;
import org.example.card.ccg.shaman.follow.Shiva;
import org.example.card.ccg.necromancer.follow.MeatGrinder;
import org.example.system.StartInit;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/** 盗版之王托尼：在场时双方牌库交换，离场（死亡、沉默、变身……）换回 */
class TonyTest {
    @BeforeAll
    static void load() throws Exception { new StartInit().run(); }

    private GameInfo newGame() {
        GameInfo info = new GameInfo("tony-room");
        List<String> a = new ArrayList<>(), b = new ArrayList<>();
        for (int i = 0; i < 20; i++) { a.add(Shiva.class.getName()); b.add(MeatGrinder.class.getName()); }
        PlayerDeck d0 = new PlayerDeck(); d0.setLeaderClass(ThePlayer.class); d0.setActiveDeck(a);
        PlayerDeck d1 = new PlayerDeck(); d1.setLeaderClass(ThePlayer.class); d1.setActiveDeck(b);
        info.zeroTurnWithDecks(null, d0, "A", null, d1, "B");
        info.getPlayerInfos()[0].setStep(0);
        info.getPlayerInfos()[1].setStep(0);
        return info;
    }
    private static PlayerInfo me(GameInfo i) { return i.getPlayerInfos()[0]; }
    private static PlayerInfo enemy(GameInfo i) { return i.getPlayerInfos()[1]; }
    private static boolean swapped(GameInfo i) {
        return me(i).getDeck().stream().allMatch(c -> c instanceof MeatGrinder)
            && enemy(i).getDeck().stream().allMatch(c -> c instanceof Shiva);
    }
    private static boolean ownersOk(GameInfo i) {
        return me(i).getDeck().stream().allMatch(c -> c.ownerPlayer() == me(i))
            && enemy(i).getDeck().stream().allMatch(c -> c.ownerPlayer() == enemy(i));
    }
    private dbzwtn play(PlayerInfo p) {
        dbzwtn t = p.getLeader().createCard(dbzwtn.class);
        p.summon(t);
        p.getInfo().startEffect();
        return t;
    }

    @Test
    void entersSwapsLeavesRestores() {
        GameInfo info = newGame();
        dbzwtn t = play(me(info));
        assertTrue(swapped(info), "入场后交换");

        assertTrue(ownersOk(info), "牌库里的卡归属跟着换");
        t.death();
        info.startEffect();
        assertFalse(swapped(info), "死亡后换回");
        assertTrue(ownersOk(info));
    }

    @Test
    void silenceRestores() {
        GameInfo info = newGame();
        dbzwtn t = play(me(info));
        t.purify();
        info.startEffect();
        assertFalse(swapped(info), "沉默后换回");
        t.death();
        info.startEffect();
        assertFalse(swapped(info), "沉默后再死亡不能又换一次");
    }

    @Test
    void twoTonysKeepSwapped() {
        GameInfo info = newGame();
        dbzwtn t1 = play(me(info));
        dbzwtn t2 = play(enemy(info));
        assertTrue(swapped(info), "两个托尼在场，仍是交换状态");
        t1.death(); info.startEffect();
        assertTrue(swapped(info), "还剩一个托尼，仍交换");
        t2.death(); info.startEffect();
        assertFalse(swapped(info), "都离场后换回");
        assertTrue(ownersOk(info));
    }

    @Test
    void diesBeforeEnterEffectResolves() {
        GameInfo info = newGame();
        dbzwtn t = me(info).getLeader().createCard(dbzwtn.class);
        me(info).summon(t);
        t.death();          // 入场效果还在队列里就被破坏
        info.startEffect();
        assertFalse(swapped(info), "从没真正生效过，不能留下交换状态");
        assertTrue(ownersOk(info));
    }
}
