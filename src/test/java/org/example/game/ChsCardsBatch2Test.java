package org.example.game;

import org.example.card.AreaCard;
import org.example.card.Card;
import org.example.card.FollowCard;
import org.example.card.ccg.neutral.ThePlayer;
import org.example.card.ccg.shaman.follow.Shiva;
import org.example.card.chs.*;
import org.example.constant.EffectTiming;
import org.example.system.StartInit;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/** r/customhearthstone 自制卡第二批：石拳祝福、贪婪的走私犯、疲竭、原始化、过量用药 */
class ChsCardsBatch2Test {

    @BeforeAll
    static void loadPrototypes() throws Exception {
        new StartInit().run();
    }

    private GameInfo newGame() {
        GameInfo info = new GameInfo("chs2-room");
        List<String> deck = new ArrayList<>();
        for (int i = 0; i < 30; i++) deck.add(Shiva.class.getName());
        PlayerDeck d0 = new PlayerDeck();
        d0.setLeaderClass(ThePlayer.class);
        d0.setActiveDeck(new ArrayList<>(deck));
        PlayerDeck d1 = new PlayerDeck();
        d1.setLeaderClass(ThePlayer.class);
        d1.setActiveDeck(new ArrayList<>(deck));
        info.zeroTurnWithDecks(null, d0, "A", null, d1, "B");
        info.getPlayerInfos()[0].setStep(0);
        info.getPlayerInfos()[1].setStep(0);
        return info;
    }

    private static PlayerInfo me(GameInfo i) { return i.getPlayerInfos()[0]; }
    private static PlayerInfo enemy(GameInfo i) { return i.getPlayerInfos()[1]; }

    private static FollowCard summon(PlayerInfo p) {
        FollowCard f = p.getLeader().createCard(Shiva.class);
        p.summon(f);
        return f;
    }

    /** 模拟“在手牌中时打出了一张牌”：触发手牌上的增幅（腐蚀）效果 */
    private static void boostHand(PlayerInfo p, Card played) {
        p.getHandCopy().forEach(c -> c.getEffects(EffectTiming.Boost).stream()
            .filter(e -> e.getCanEffect().test(played))
            .forEach(e -> e.getEffect().accept(played)));
    }

    @Test
    void stonefistSetsStatsAndCorruptGivesBuff() {
        GameInfo info = newGame();
        FollowCard f = summon(me(info));
        f.setHp(1);
        StonefistBlessing sb = me(info).getLeader().createCard(StonefistBlessing.class);
        sb.getPlay().effect().accept(0, List.of(f));
        assertEquals(6, f.getAtk());
        assertEquals(7, f.getMaxHp());
        assertEquals(7, f.getHp());

        // 腐蚀：费用不高于它的牌不触发，更高的才触发
        StonefistBlessing sb2 = me(info).getLeader().createCard(StonefistBlessing.class);
        me(info).getHand().add(sb2);
        Card cheap = me(info).getLeader().createCard(Shiva.class);
        cheap.setCost(4);
        boostHand(me(info), cheap);
        assertFalse(sb2.isCorrupted());
        Card expensive = me(info).getLeader().createCard(Shiva.class);
        expensive.setCost(5);
        boostHand(me(info), expensive);
        assertTrue(sb2.isCorrupted());

        FollowCard g = summon(me(info));
        int atk = g.getAtk(), maxHp = g.getMaxHp();
        sb2.getPlay().effect().accept(0, List.of(g));
        assertEquals(atk + 6, g.getAtk());
        assertEquals(maxHp + 7, g.getMaxHp());
    }

    @Test
    void stonefistOnlyTargetsFriendlyFollowers() {
        GameInfo info = newGame();
        FollowCard mine = summon(me(info));
        FollowCard theirs = summon(enemy(info));
        StonefistBlessing sb = me(info).getLeader().createCard(StonefistBlessing.class);
        List<GameObj> targets = sb.getPlay().canTargets().get().get(0);
        assertTrue(targets.contains(mine));
        assertFalse(targets.contains(theirs));
    }

    @Test
    void smugglerDrawsFiveAndDoublesTheirCost() {
        GameInfo info = newGame();
        me(info).getHand().clear();
        GreedySmuggler s = me(info).getLeader().createCard(GreedySmuggler.class);
        assertEquals(2, s.getCost());
        int base = me(info).getDeck().get(0).getCost();
        s.getPlay().effect().accept(0, List.of());
        assertEquals(5, me(info).getHand().size());
        me(info).getHand().forEach(c -> assertEquals(base * 2, c.getCost()));
    }

    @Test
    void smugglerIgnoresCardsBurnedByFullHand() {
        GameInfo info = newGame();
        PlayerInfo p = me(info);
        while (p.getHand().size() < p.getHandMax() - 2) p.getHand().add(p.getLeader().createCard(Shiva.class));
        int before = p.getHand().size();
        GreedySmuggler s = p.getLeader().createCard(GreedySmuggler.class);
        s.getPlay().effect().accept(0, List.of());
        assertEquals(p.getHandMax(), p.getHand().size());
        assertEquals(before, p.getHandMax() - 2);
    }

    @Test
    void exhaustionMakesSkillPassiveAndSilencesSummons() {
        GameInfo info = newGame();
        String leaderName = me(info).getLeader().getName();
        Card ex = me(info).getLeader().createCard(Exhaustion.class);
        ex.getPlay().effect().accept(0, List.of());
        Leader leader = me(info).getLeader();
        assertInstanceOf(Exhaustion.ExhaustedLeader.class, leader);
        assertEquals(leaderName, leader.getName(), "主战者本身不变，只换技能");
        assertFalse(leader.isCanUseSkill());
        leader.setCanUseSkill(true);// 回合开始会重置，被动技能仍然不能用
        assertFalse(leader.isCanUseSkill());

        FollowCard mine = me(info).getLeader().createCard(Shiva.class);
        mine.addKeyword("守护");
        me(info).summon(mine);
        assertFalse(mine.hasKeyword("守护"), "我方召唤的随从被沉默");

        FollowCard theirs = enemy(info).getLeader().createCard(Shiva.class);
        theirs.addKeyword("守护");
        enemy(info).summon(theirs);
        assertTrue(theirs.hasKeyword("守护"), "每回合只沉默第一个被召唤的随从");
        info.setTotalTurns(info.getTotalTurns() + 1);
        FollowCard next = enemy(info).getLeader().createCard(Shiva.class);
        next.addKeyword("守护");
        enemy(info).summon(next);
        assertFalse(next.hasKeyword("守护"), "下一回合敌方召唤的第一个随从被沉默");
    }

    @Test
    void primalizeSilencesThenGivesStormAndIsEthereal() {
        GameInfo info = newGame();
        FollowCard f = summon(me(info));
        f.addKeyword("守护");
        Primalize p = me(info).getLeader().createCard(Primalize.class);
        assertTrue(p.hasKeyword("虚无"));
        p.getPlay().effect().accept(0, List.of(f));
        assertFalse(f.hasKeyword("守护"));
        assertTrue(f.hasKeyword("疾驰"));
    }

    @Test
    void silenceRemovesAurasProvidedByTheFollower() {
        GameInfo info = newGame();
        FollowCard source = summon(me(info));
        FollowCard other = summon(me(info));
        source.addKeywordAura(Aura.Side.OWN, x -> x != source, "守护");
        assertTrue(other.hasKeyword("守护"));
        source.purify();
        assertFalse(other.hasKeyword("守护"), "沉默后光环失效");
    }

    @Test
    void overdoseOnlyTargetsDamagedFollowersAndKillsOnOverheal() {
        GameInfo info = newGame();
        FollowCard healthy = summon(enemy(info));
        FollowCard hurt = summon(enemy(info));
        hurt.setHp(hurt.getMaxHp() - 1);
        Overdose o = me(info).getLeader().createCard(Overdose.class);
        List<GameObj> targets = o.getPlay().canTargets().get().get(0);
        assertTrue(targets.contains(hurt));
        assertFalse(targets.contains(healthy));
        assertFalse(targets.contains(me(info).getLeader()), "不能指定主战者");

        o.getPlay().effect().accept(0, List.of(hurt));
        info.startEffect();
        assertFalse(hurt.atArea(), "过量治疗致死");
        assertTrue(healthy.atArea());
    }

    @Test
    void healReportsOverhealAmount() {
        GameInfo info = newGame();
        FollowCard f = summon(me(info));
        f.setHp(f.getMaxHp() - 3);
        assertEquals(0, f.heal(3));
        f.setHp(f.getMaxHp() - 3);
        assertEquals(7, f.heal(10));
    }
}
