package org.example.game;

import org.example.card.AreaCard;
import org.example.card.Card;
import org.example.card.FollowCard;
import org.example.card.ccg.fairy.amulet.WoodOfBrambles;
import org.example.card.ccg.neutral.ThePlayer;
import org.example.card.ccg.shaman.follow.Shiva;
import org.example.constant.EffectTiming;
import org.example.system.StartInit;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/** 光环：荆棘之森在场时我方全部随从（含之后召唤的）交战时对交战对象造成1点伤害 */
class AuraTest {

    @BeforeAll
    static void load() throws Exception {
        new StartInit().run();
    }

    private GameInfo newGame() {
        GameInfo info = new GameInfo("aura-room");
        List<Class<? extends Card>> deck = new ArrayList<>();
        for (int i = 0; i < 30; i++) deck.add(Shiva.class);
        PlayerDeck d0 = new PlayerDeck();
        d0.setLeaderClass(ThePlayer.class);
        d0.setActiveDeck(new ArrayList<>(deck));
        PlayerDeck d1 = new PlayerDeck();
        d1.setLeaderClass(ThePlayer.class);
        d1.setActiveDeck(new ArrayList<>(deck));
        info.zeroTurnWithDecks(null, d0, "A", null, d1, "B");
        return info;
    }

    private static FollowCard follow(PlayerInfo p, int atk, int hp) {
        return p.getLeader().createCard(Shiva.class, atk, hp);
    }

    @Test
    void coversFollowersBeforeAndAfterAndStopsWhenGone() {
        GameInfo info = newGame();
        PlayerInfo me = info.getPlayerInfos()[0];
        PlayerInfo enemy = info.getPlayerInfos()[1];

        FollowCard before = follow(me, 1, 10);
        me.summon(before);
        WoodOfBrambles wood = me.getLeader().createCard(WoodOfBrambles.class);
        me.summon(wood);
        FollowCard after = follow(me, 1, 10);
        me.summon(after);   // 原来的实现收不到 WhenSummon（参数是列表），之后召唤的随从拿不到效果

        assertEquals(1, before.getEffects(EffectTiming.WhenBattle).size());
        assertEquals(1, after.getEffects(EffectTiming.WhenBattle).size());
        after.refreshAuraMark();
        assertTrue(after.getAuraMark().contains("荆棘之森"));

        // 交战时：荆棘对交战对象造成 1 点（attack() 里会推送棋盘、需要 Spring，这里直接结算交战时机）
        FollowCard target = follow(enemy, 0, 10);
        enemy.summon(target);
        after.useEffectsAndSettle(EffectTiming.WhenBattle, new Damage(after, target));
        assertEquals(9, target.getHp());

        // 敌方随从不受我方光环影响
        assertTrue(target.getEffects(EffectTiming.WhenBattle).isEmpty());

        // 随从回手后不再拥有
        before.removeWhenAtArea();
        assertTrue(before.getEffects(EffectTiming.WhenBattle).isEmpty());

        // 荆棘之森离场后全部失效
        wood.removeWhenAtArea();
        assertTrue(after.getEffects(EffectTiming.WhenBattle).isEmpty());
        after.refreshAuraMark();
        assertEquals("", after.getAuraMark());
    }

    @Test
    void auraListIsNotSerializedOrShared() {
        GameInfo info = newGame();
        AreaCard a = info.getPlayerInfos()[0].getLeader().createCard(WoodOfBrambles.class);
        AreaCard b = info.getPlayerInfos()[0].getLeader().createCard(WoodOfBrambles.class);
        assertEquals(1, a.getAuras().size());
        assertNotSame(a.getAuras(), b.getAuras());
    }
}
