package org.example.game;

import org.example.card.Card;
import org.example.card.FollowCard;
import org.example.card._derivant.Derivant;
import org.example.card.ccg.necromancer.follow.CorpseBride;
import org.example.card.ccg.necromancer.follow.MeatGrinder;
import org.example.card.ccg.necromancer.follow.MinoDaydreamingReaper;
import org.example.card.ccg.necromancer.follow.RulenyeScreamingSilence;
import org.example.card.ccg.necromancer.spell.PlaguedGrain;
import org.example.card.ccg.neutral.ThePlayer;
import org.example.card.ccg.shaman.follow.Shiva;
import org.example.card.dota.follow.ShadowShaman;
import org.example.constant.CounterKey;
import org.example.constant.EffectTiming;
import org.example.system.StartInit;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/** 用户反馈的卡牌问题：每条都按卡面描述写出预期 */
class ReportedCardsTest {

    @BeforeAll
    static void load() throws Exception {
        new StartInit().run();
    }

    private GameInfo newGame() {
        GameInfo info = new GameInfo("reported-room");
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

    /** 带亡语、复生的随从被葬送：以沉默状态出场再死亡，亡语、复生都不触发 */
    @Test
    void burialIsSilentNoDeathrattleNoReborn() {
        GameInfo info = newGame();
        PlayerInfo me = me(info);
        FollowCard f = me.getLeader().createCard(Shiva.class);
        int[] rattles = {0};
        f.addEffects(new Effect(f, f, EffectTiming.DeathRattle, o -> rattles[0]++));
        f.getKeywords().add("复生");
        me.getDeck().addFirst(f);
        int grave = me.getGraveyard().size();
        assertTrue(me.burial(f));
        info.startEffect();
        assertEquals(0, rattles[0], "亡语不触发");
        assertFalse(f.atArea(), "没有复生");
        assertFalse(me.getDeck().contains(f));
        assertEquals(grave + 1, me.getGraveyard().size());
        assertTrue(f.getHistory().contains("被葬送"));
    }

    @Test
    void meatGrinderBuriesADeckFollowerAndAddsTwo() {
        GameInfo info = newGame();
        PlayerInfo me = me(info);
        int deck = me.getDeck().size();
        int count = me.getGraveyardCount();
        int grave = me.getGraveyard().size();
        me.getLeader().createCard(MeatGrinder.class).getPlay().effect().accept(0, List.of());
        info.startEffect();
        assertEquals(deck - 1, me.getDeck().size(), "牌库少1张");
        assertEquals(grave + 1, me.getGraveyard().size(), "被葬送的牌进墓地");
        assertEquals(count + 3, me.getGraveyardCount(), "墓地数：葬送的1张 + 额外2");
    }

    @Test
    void plaguedGrainNeedsNoTarget() {
        GameInfo info = newGame();
        PlaguedGrain g = me(info).getLeader().createCard(PlaguedGrain.class);
        assertEquals(0, g.getPlay().targetNum());
        int deck = me(info).getDeck().size();
        int count = me(info).getGraveyardCount();
        g.getPlay().effect().accept(0, List.of());
        assertEquals(deck + 4, me(info).getDeck().size());
        assertEquals(count + 3, me(info).getGraveyardCount());
    }

    /** 谷物箱：抽到时自动施放 → 召唤1个僵尸，抽1张牌 */
    @Test
    void crateAutoCastsWhenDrawn() {
        GameInfo info = newGame();
        PlayerInfo me = me(info);
        me.getHand().clear();
        PlaguedGrain.Crate crate = me.getLeader().createCard(PlaguedGrain.Crate.class);
        me.getDeck().addFirst(crate);
        int deck = me.getDeck().size();
        me.draw(1);
        info.startEffect();
        assertTrue(me.getArea().stream().anyMatch(a -> a instanceof Derivant.Zombie), "召唤了僵尸：" + me.getArea());
        assertFalse(me.getHand().contains(crate), "谷物箱不留在手牌");
        assertEquals(deck - 2, me.getDeck().size(), "抽了谷物箱，又抽1张");
        assertEquals(1, me.getHand().size());
    }

    @Test
    void corpseBrideSummonsBuffedGhost() {
        GameInfo info = newGame();
        PlayerInfo me = me(info);
        me.countToGraveyard(5);
        CorpseBride bride = me.getLeader().createCard(CorpseBride.class);
        me.summon(bride);
        bride.getPlay().effect().accept(0, List.of());
        FollowCard ghost = (FollowCard) me.getArea().stream().filter(a -> a instanceof Derivant.Ghost).findFirst().orElse(null);
        assertNotNull(ghost, "怨灵在场上");
        assertEquals(6, ghost.getAtk(), "死灵术5：1+5");
    }

    @Test
    void minoSubMarkAndThresholdIsMoreThanFive() {
        GameInfo info = newGame();
        PlayerInfo me = me(info);
        MinoDaydreamingReaper mino = me.getLeader().createCard(MinoDaydreamingReaper.class);
        for (int i = 0; i < 5; i++) me.count(EffectTiming.DeathRattle.getName());
        assertEquals("本场对战发动亡语5次", mino.getSubMark());
        me.summon(mino);
        mino.getPlay().effect().accept(0, List.of());
        assertEquals(1, mino.getAtk(), "5次不大于5");
        me.count(EffectTiming.DeathRattle.getName());
        MinoDaydreamingReaper mino2 = me.getLeader().createCard(MinoDaydreamingReaper.class);
        me.summon(mino2);
        mino2.getPlay().effect().accept(0, List.of());
        assertEquals(5, mino2.getAtk(), "6次：+4/+4");
    }

    @Test
    void screamDiffusionSummonsByRulenyeDeaths() {
        GameInfo info = newGame();
        PlayerInfo me = me(info);
        me.count(CounterKey.DEATH_PREFIX + "绝叫沉默·鲁鲁纳伊", 3);
        Card spell = me.getLeader().createCard(RulenyeScreamingSilence.ScreamDiffusion.class);
        assertEquals("X等于3", spell.getSubMark());
        spell.getPlay().effect().accept(0, List.of());
        long n = me.getArea().stream().filter(a -> a instanceof RulenyeScreamingSilence).count();
        assertEquals(3, n, "召唤3个鲁鲁纳伊");
        me.getArea().stream().filter(a -> a instanceof RulenyeScreamingSilence)
            .forEach(a -> assertTrue(a.getEffects(EffectTiming.DeathRattle).isEmpty(), "移除亡语"));
    }

    @Test
    void exhaustionSilencesFirstSummonEachTurn() {
        GameInfo info = newGame();
        PlayerInfo me = me(info);
        me.getLeader().createCard(org.example.card.chs.Exhaustion.class).getPlay().effect().accept(0, List.of());
        FollowCard a = me.getLeader().createCard(Shiva.class);
        a.getKeywords().add("守护");
        me.summon(a);
        info.startEffect();
        assertFalse(a.hasKeyword("守护"), "本回合第一次召唤被沉默：" + a.getKeywords());
        FollowCard b = me.getLeader().createCard(Shiva.class);
        b.getKeywords().add("守护");
        me.summon(b);
        info.startEffect();
        assertTrue(b.hasKeyword("守护"), "第二次不沉默");
        FollowCard e = enemy(info).getLeader().createCard(Shiva.class);
        e.getKeywords().add("守护");
        enemy(info).summon(e);
        info.startEffect();
        assertTrue(e.hasKeyword("守护"), "本回合已经沉默过一次");
        assertTrue(a.isSilenced());
        assertFalse(b.isSilenced());
        // 下一回合：第一次召唤又会被沉默（敌方召唤也算）
        info.setTotalTurns(info.getTotalTurns() + 1);
        FollowCard e2 = enemy(info).getLeader().createCard(Shiva.class);
        e2.getKeywords().add("守护");
        enemy(info).summon(e2);
        assertFalse(e2.hasKeyword("守护"));
    }

    @Test
    void shadowRazeDamagesItsSlot() {
        GameInfo info = newGame();
        PlayerInfo me = me(info);
        List<FollowCard> foes = new ArrayList<>();
        for (int i = 0; i < 3; i++) {
            FollowCard f = enemy(info).getLeader().createCard(org.example.card.dota.spell.RoosterCrow.SentinelCorps.class);
            f.setHp(5); f.setMaxHp(5);
            enemy(info).summon(f);
            foes.add(f);
        }
        org.example.card.dota.follow.Nevermore sf = me.getLeader().createCard(org.example.card.dota.follow.Nevermore.class);
        me.summon(sf);
        me.getHand().clear();
        sf.getPlay().effect().accept(0, List.of());
        List<Card> razes = new ArrayList<>(me.getHand());
        assertEquals(3, razes.size());
        me.setPpNum(10);
        for (Card r : razes) r.play(new ArrayList<>(), 0);
        info.startEffect();
        for (FollowCard f : foes) assertEquals(3, f.getHp(), "每个位置各受2点：" + f.getName());
    }

    /** 出兵的号角给对手召唤的兵必须归对手，否则伤害打不上 */
    @Test
    void roosterCrowEnemyCorpsBelongToEnemy() {
        GameInfo info = newGame();
        me(info).getLeader().createCard(org.example.card.dota.spell.RoosterCrow.class).getPlay().effect().accept(0, List.of());
        me(info).getLeader().useEffects(EffectTiming.EnemyEndTurn);
        assertEquals(3, enemy(info).getArea().size());
        for (var a : enemy(info).getArea()) {
            assertTrue(a.atArea(), a.getName() + "应在场");
            assertTrue(a instanceof org.example.card.dota.spell.RoosterCrow.ScourgeCorps);
        }
        FollowCard f = (FollowCard) enemy(info).getArea().get(0);
        new Damage(me(info).getLeader(), f, 1).apply();
        assertEquals(0, f.getHp());
    }

    /** 装备在手牌里下发给客户端的加成数值要正确（原来圣剑显示 +0） */
    @Test
    void equipmentStatsAreSerialized() {
        GameInfo info = newGame();
        var gson = new org.example.system.GsonConfig().gson();
        var rapier = me(info).getLeader().createCard(org.example.card.dota.equipment.DivineRapier.class);
        assertTrue(gson.toJson(rapier).contains("\"addAtk\":30"), gson.toJson(rapier));
        var vanguard = me(info).getLeader().createCard(org.example.card.dota.equipment.Vanguard.class);
        assertTrue(gson.toJson(vanguard).contains("\"addHp\":2"));
        // 装备上去后随从确实 +30
        FollowCard f = me(info).getLeader().createCard(Shiva.class);
        me(info).summon(f);
        int atk = f.getAtk();
        f.equip(rapier);
        assertEquals(atk + 30, f.getAtk());
    }

    /** 打Call宅男、服装裁缝：随机友方随从不能选到自己 */
    @Test
    void fanfareRandomFriendExcludesSelf() {
        GameInfo info = newGame();
        for (int i = 0; i < 20; i++) {
            var otaku = me(info).getLeader().createCard(org.example.card.paripi.follow.CallingOtaku.class);
            me(info).summon(otaku);
            otaku.getPlay().effect().accept(0, List.of());
            assertEquals(0, otaku.getAtk(), "只有自己在场时不能给自己 +1");
            otaku.removeWhenAtArea();
        }
        var tailor = me(info).getLeader().createCard(org.example.card.ccg.festival.follow.fzcf.class);
        me(info).summon(tailor);
        tailor.getPlay().effect().accept(0, List.of());
        assertEquals(2, tailor.getAtk());
    }

    /** 生命值已归零（还没结算死亡）的随从不能再攻击，也不能攻击已归零的随从 */
    @Test
    void deadFollowerCannotAttack() {
        GameInfo info = newGame();
        FollowCard a = me(info).getLeader().createCard(Shiva.class);
        me(info).summon(a);
        FollowCard b = enemy(info).getLeader().createCard(Shiva.class);
        enemy(info).summon(b);
        int bHp = b.getHp();
        a.setHp(0);
        a.attack(b);
        assertEquals(bHp, b.getHp(), "0 血随从不应造成攻击伤害");
        a.setHp(5);
        int aHp = a.getHp();
        b.setHp(-1);
        a.attack(b);
        assertEquals(aHp, a.getHp(), "不能攻击已归零的随从");
    }

    /** 满血时吸血不刷“回复0点” */
    @Test
    void fullHpHealHasNoZeroMessage() {
        GameInfo info = newGame();
        me(info).heal(3);
        assertTrue(info.getBattleLog().stream().noneMatch(m -> m.contains("回复0点")));
    }

    /** 叉形闪电：敌方前3个位置的随从各受3点伤害，前面的死了也不会漏打后面的 */
    @Test
    void forkedLightningHitsFirstThreeEvenIfOneDies() {
        GameInfo info = newGame();
        List<FollowCard> foes = new ArrayList<>();
        for (int i = 0; i < 4; i++) {
            FollowCard f = enemy(info).getLeader().createCard(Shiva.class);
            enemy(info).summon(f);
            foes.add(f);
        }
        foes.get(0).setHp(1);// 第一个会被打死
        int hp = foes.get(1).getHp();
        Card spell = me(info).getLeader().createCard(ShadowShaman.ForkedLightning.class);
        spell.getPlay().effect().accept(0, List.of());
        info.startEffect();
        assertFalse(foes.get(0).atArea());
        assertEquals(hp - 3, foes.get(1).getHp());
        assertEquals(hp - 3, foes.get(2).getHp());
        assertEquals(hp, foes.get(3).getHp(), "第4个位置不受伤");
    }
}
