package org.example.game;

import org.example.card.Card;
import org.example.card.anime.chainsawman.follow.ChainsawMan;
import org.example.card.ccg.neutral.ThePlayer;
import org.example.card.ccg.shaman.follow.Shiva;
import org.example.system.StartInit;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/** 灵魂绑定：链锯模式绑定创造它的链锯恶魔 */
class SoulBindTest {

    @BeforeAll
    static void load() throws Exception {
        new StartInit().run();
    }

    private GameInfo newGame() {
        GameInfo info = new GameInfo("soulbind-room");
        List<Class<? extends Card>> deck = new ArrayList<>();
        for (int i = 0; i < 30; i++) deck.add(Shiva.class);
        PlayerDeck d0 = new PlayerDeck();
        d0.setLeaderClass(ThePlayer.class);
        d0.setActiveDeck(new ArrayList<>(deck.stream().map(Class::getName).toList()));
        PlayerDeck d1 = new PlayerDeck();
        d1.setLeaderClass(ThePlayer.class);
        d1.setActiveDeck(new ArrayList<>(deck.stream().map(Class::getName).toList()));
        info.zeroTurnWithDecks(null, d0, "A", null, d1, "B");
        return info;
    }

    @Test
    void chainsawModeBindsToItsCreator() {
        GameInfo info = newGame();
        PlayerInfo me = info.getPlayerInfos()[0];
        ChainsawMan man = me.getLeader().createCard(ChainsawMan.class);
        ChainsawMan other = me.getLeader().createCard(ChainsawMan.class);
        me.summon(man);
        me.summon(other);
        man.getPlay().effect().accept(0, List.of());
        Card mode = me.getHand().stream().filter(c -> c instanceof ChainsawMan.ChainsawMode).findFirst().orElseThrow();

        assertTrue(mode.getRace().contains("灵魂绑定"));
        assertEquals("", mode.getMark().trim(), "不再写【指定：链锯人】");
        assertEquals(man.id, mode.getSoulBindId(), "前端连线用的绑定对象 id");
        assertEquals(List.of(man), mode.getPlay().canTargets().get().get(0), "只能装备给自己的创造者");

        man.removeWhenAtArea();
        assertFalse(me.getHand().contains(mode), "绑定对象离场后从手牌除外");
    }

    @Test
    void tokenCreatedWithStatsUsesThemAsBase() {
        GameInfo info = newGame();
        org.example.card.FollowCard t = info.getPlayerInfos()[0].getLeader().createCard(Shiva.class, 5, 6);
        assertEquals(5, t.getBaseAtk());
        assertEquals(6, t.getBaseMaxHp());
    }

    @Test
    void ordinaryCardHasNoSoulBind() {
        GameInfo info = newGame();
        Card c = info.getPlayerInfos()[0].getLeader().createCard(Shiva.class);
        assertNull(c.getSoulBindId());
    }
}
