package org.example.game;

import org.example.card.AreaCard;
import org.example.card.Card;
import org.example.card.FollowCard;
import org.example.card.ccg.fairy.amulet.WoodOfBrambles;
import org.example.card.ccg.festival.follow.ccgm;
import org.example.card.ccg.neutral.amulet.TestOfStrength;
import org.example.card.ccg.nemesis.amulet.NilpotentEntity;
import org.example.card.other.rule.amulet.HearthstoneBattleChess;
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
        d0.setActiveDeck(new ArrayList<>(deck.stream().map(Class::getName).toList()));
        PlayerDeck d1 = new PlayerDeck();
        d1.setLeaderClass(ThePlayer.class);
        d1.setActiveDeck(new ArrayList<>(deck.stream().map(Class::getName).toList()));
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

    @Test
    void achooGivesGuardToBothSidesWhileInPlay() {
        GameInfo info = newGame();
        PlayerInfo me = info.getPlayerInfos()[0];
        PlayerInfo enemy = info.getPlayerInfos()[1];
        FollowCard ownGuard = follow(me, 1, 1);
        ownGuard.addKeyword("守护");   // 自带守护
        me.summon(ownGuard);
        TestOfStrength achoo = me.getLeader().createCard(TestOfStrength.class);
        me.summon(achoo);
        FollowCard mine = follow(me, 1, 1);
        me.summon(mine);
        FollowCard theirs = follow(enemy, 1, 1);
        enemy.summon(theirs);   // 之后敌方召唤的也有

        assertTrue(mine.hasKeyword("守护"));
        assertTrue(theirs.hasKeyword("守护"));
        assertFalse(mine.getKeywords().contains("守护"), "光环不改随从自己的关键词");
        mine.refreshAuraMark();
        assertEquals(List.of("守护"), mine.getAuraKeywords());
        ownGuard.refreshAuraMark();
        assertTrue(ownGuard.getAuraKeywords().isEmpty(), "已自带的关键词不重复下发");

        // 随从回手：不再有守护
        mine.removeWhenAtArea();
        assertFalse(mine.hasKeyword("守护"));

        // 阿秋霸离场：光环守护消失，自带守护保留（原实现会把自带的守护也摘掉）
        achoo.removeWhenAtArea();
        assertFalse(theirs.hasKeyword("守护"));
        assertTrue(ownGuard.hasKeyword("守护"));
    }

    @Test
    void ccgmDisarmsOnlyChosenEnemyWhileAlive() {
        GameInfo info = newGame();
        PlayerInfo me = info.getPlayerInfos()[0];
        PlayerInfo enemy = info.getPlayerInfos()[1];
        FollowCard a = follow(enemy, 3, 3);
        FollowCard b = follow(enemy, 3, 3);
        enemy.summon(List.of(a, b));
        ccgm c = me.getLeader().createCard(ccgm.class);
        me.summon(c);
        c.getPlay().effect().accept(0, List.of(a));
        assertTrue(a.hasKeyword("缴械"));
        assertFalse(b.hasKeyword("缴械"));
        c.removeWhenAtArea();
        assertFalse(a.hasKeyword("缴械"));
    }

    @Test
    void battleChessRemovesBothKeywordsWhenGone() {
        GameInfo info = newGame();
        PlayerInfo me = info.getPlayerInfos()[0];
        HearthstoneBattleChess chess = me.getLeader().createCard(HearthstoneBattleChess.class);
        me.summon(chess);
        FollowCard f = follow(me, 1, 1);
        me.summon(f);
        assertTrue(f.hasKeyword("缴械") && f.hasKeyword("疾驰"));
        chess.removeWhenAtArea();
        assertFalse(f.hasKeyword("缴械"));
        assertFalse(f.hasKeyword("疾驰"), "原实现离场后疾驰残留");
    }

    private static int leaderDamageAfterAuras(PlayerInfo p, int dmg) {
        Damage d = new Damage(p.getEnemy() == null ? p.getLeader() : p.getEnemy().getLeader(), p.getLeader(), dmg);
        p.getLeader().useEffects(EffectTiming.BeforeDamaged, d);
        return d.getDamage();
    }

    @Test
    void nilpotentEntityLeaderAuraStacksAndCleansUp() {
        GameInfo info = newGame();
        PlayerInfo me = info.getPlayerInfos()[0];
        NilpotentEntity a = me.getLeader().createCard(NilpotentEntity.class);
        NilpotentEntity b = me.getLeader().createCard(NilpotentEntity.class);
        me.summon(a);
        me.summon(b);
        assertEquals(3, leaderDamageAfterAuras(me, 5));
        assertEquals(2, leaderDamageAfterAuras(me, 2), "3 点以下不变");
        assertEquals(2, me.getLeader().snapshotAffectingCards().size(), "状态提示显示两张来源");

        // 原实现：第二张因“不能叠加”没挂上，第一张离场后就没有减伤了
        a.removeWhenAtArea();
        assertEquals(3, leaderDamageAfterAuras(me, 5));

        b.removeWhenAtArea();
        assertEquals(5, leaderDamageAfterAuras(me, 5));
        assertTrue(me.getLeader().snapshotAffectingCards().isEmpty(), "离场后状态提示不残留");
        // 敌方主战者不受影响
        PlayerInfo enemy = info.getPlayerInfos()[1];
        NilpotentEntity c = me.getLeader().createCard(NilpotentEntity.class);
        me.summon(c);
        assertTrue(enemy.getLeader().activeAuras().isEmpty());
    }
}
