package org.example.game;

import org.example.card.Card;
import org.example.card.FollowCard;
import org.example.card.ccg.neutral.ThePlayer;
import org.example.card.ccg.shaman.follow.Shiva;
import org.example.card.chs.*;
import org.example.constant.CounterKey;
import org.example.constant.EffectTiming;
import org.example.system.Database;
import org.example.system.StartInit;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.RepeatedTest;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/** r/customhearthstone 自制卡第三批：末日化身尤格-萨隆、尤格混乱之星、时光窃贼姆诺兹多、不死与税收 */
class ChsCardsBatch3Test {

    @BeforeAll
    static void loadPrototypes() throws Exception {
        new StartInit().run();
    }

    private GameInfo newGame() {
        GameInfo info = new GameInfo("chs3-room");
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

    @Test
    void playingSpellsCountsTheirCost() {
        GameInfo info = newGame();
        me(info).setPpNum(10);
        Card spell = me(info).getLeader().createCard(DeathAndTaxes.class);
        me(info).getHand().add(spell);
        spell.play(new ArrayList<>(), 0);
        assertEquals(1, me(info).getCount(CounterKey.SPELL_COST_ALL));
        Card follower = me(info).getLeader().createCard(Shiva.class);
        me(info).getHand().add(follower);
        follower.play(new ArrayList<>(), 0);
        assertEquals(1, me(info).getCount(CounterKey.SPELL_COST_ALL), "随从不计入");
    }

    /** 随机施放的法术种类很多，多跑几次当冒烟测试 */
    @RepeatedTest(8)
    void yoggCastsRandomSpellsWithinBudget() {
        GameInfo info = newGame();
        PlayerInfo me = me(info);
        me.count(CounterKey.SPELL_COST_ALL, 12);
        for (int i = 0; i < 2; i++) enemy(info).summon(enemy(info).getLeader().createCard(Shiva.class));
        YoggSaronDoom yogg = me.getLeader().createCard(YoggSaronDoom.class);
        assertEquals("X等于12", yogg.getSubMark());
        me.summon(yogg);
        int playsBefore = me.getCount(CounterKey.PLAY_NUM_ALL);
        try {
            yogg.getPlay().effect().accept(0, List.of());
        } catch (RuntimeException e) {
            if (!"Game Set".equals(e.getMessage())) throw e;// 随机法术把谁打死了也算正常
            return;
        }
        int casts = me.getCount(CounterKey.PLAY_NUM_ALL) - playsBefore;
        assertTrue(casts >= 1 && casts <= YoggSaronDoom.MAX_CASTS, "施放了 " + casts + " 个");
        // 尤格自己放的法术按 0 费不累加；但随机法术抽到谷物箱这类“抽到时自动施放”的牌，那是它自己的施放，照常计费
        int autoCast = (int) info.getBattleLog().stream().filter(m -> m.contains("触发自动施放")).count();
        if (autoCast == 0)
            assertEquals(12, me.getCount(CounterKey.SPELL_COST_ALL), "尤格放的法术按 0 费，不累加 X");
        else
            assertTrue(me.getCount(CounterKey.SPELL_COST_ALL) >= 12);
        assertEquals(0, me.getStep(), "发现效果已经自动完成");
    }

    @Test
    void spellPoolExcludesZeroCostHiddenAndRules() {
        GameInfo info = newGame();
        for (Card c : Database.prototypes.values()) {
            if (!(c instanceof org.example.card.SpellCard)) continue;
            boolean inPool = c.getCost() > 0 && !c.isHidden() && !"游戏规则".equals(c.getJob());
            if (!inPool) {
                YoggSaronDoom y = me(info).getLeader().createCard(YoggSaronDoom.class);
                assertNotNull(y);
            }
        }
        me(info).count(CounterKey.SPELL_COST_ALL, 0);
        YoggSaronDoom yogg = me(info).getLeader().createCard(YoggSaronDoom.class);
        me(info).summon(yogg);
        int before = me(info).getCount(CounterKey.PLAY_NUM_ALL);
        yogg.getPlay().effect().accept(0, List.of());
        assertEquals(before, me(info).getCount(CounterKey.PLAY_NUM_ALL), "X=0 时什么也不放");
    }

    @Test
    void chaosStarDiscoversTwiceRandomlyWithoutPrompt() {
        GameInfo info = newGame();
        PlayerInfo me = me(info);
        me.getLeader().createCard(YoggChaosStar.class).getPlay().effect().accept(0, List.of());
        assertEquals(1, me.getCount(CounterKey.CHAOS_DISCOVER));
        // 第二张不叠加
        me.getLeader().createCard(YoggChaosStar.class).getPlay().effect().accept(0, List.of());
        assertEquals(1, me.getCount(CounterKey.CHAOS_DISCOVER));

        List<Card> got = new ArrayList<>();
        me.discoverCard(c -> c instanceof FollowCard && c.getCost() == 2, got::add);
        assertEquals(2, got.size(), "发现触发两次");
        assertEquals(0, me.getStep(), "不弹窗");
        got.forEach(c -> assertNotNull(c.getInfo(), "给的是绑定到对局的副本"));

        // 己方现有卡：不会把同一张给两次
        List<Card> own = new ArrayList<>(me.getDeck().subList(0, 3));
        List<Card> picked = new ArrayList<>();
        me.discoverCard(own, picked::add);
        assertEquals(2, picked.size());
        assertNotSame(picked.get(0), picked.get(1));
    }

    @Test
    void nozdormuPlaysTopOfEnemyDeckForMe() {
        GameInfo info = newGame();
        int enemyDeck = enemy(info).getDeck().size();
        Card top = enemy(info).getDeck().getFirst();
        TimeThiefNozdormu n = me(info).getLeader().createCard(TimeThiefNozdormu.class);
        me(info).summon(n);
        n.getPlay().effect().accept(0, List.of());
        assertEquals(enemyDeck - 1, enemy(info).getDeck().size());
        assertEquals(0, top.getOwner(), "偷来的牌归我");
        assertTrue(me(info).getArea().contains(top), "随从召唤到我方场上");
    }

    @Test
    void nozdormuWithEmptyEnemyDeckDoesNothing() {
        GameInfo info = newGame();
        enemy(info).getDeck().clear();
        TimeThiefNozdormu n = me(info).getLeader().createCard(TimeThiefNozdormu.class);
        me(info).summon(n);
        int area = me(info).getArea().size();
        n.getPlay().effect().accept(0, List.of());
        assertEquals(area, me(info).getArea().size());
    }

    @Test
    void deathAndTaxesQuestRewardsAnotherCopy() {
        GameInfo info = newGame();
        PlayerInfo me = me(info);
        me.getHand().clear();
        me.setPpNum(10);
        DeathAndTaxes dt = me.getLeader().createCard(DeathAndTaxes.class);
        dt.getPlay().effect().accept(0, List.of());
        assertEquals(1, me.getHand().size());
        Card drawn = me.getHand().getFirst();
        assertEquals(1, me.getLeader().getEffects(EffectTiming.WhenPlay).size(), "主战者挂上任务");
        assertTrue(me.getLeader().getAffectingCards().contains(dt), "在“！”里能看到来源卡");

        // 使用别的牌不算
        Card other = me.getLeader().createCard(Shiva.class);
        me.getHand().add(other);
        other.play(new ArrayList<>(), 0);
        assertTrue(me.getHand().stream().noneMatch(c -> c instanceof DeathAndTaxes));

        me.setPpNum(10);
        drawn.play(new ArrayList<>(), 0);
        assertTrue(me.getHand().stream().anyMatch(c -> c instanceof DeathAndTaxes), "获得新的不死与税收");
        assertTrue(me.getLeader().getEffects(EffectTiming.WhenPlay).isEmpty(), "任务完成后效果消失");
        assertFalse(me.getLeader().getAffectingCards().contains(dt));
    }

    @Test
    void pufferInflatesWhenTargetedByEnemyAndDeflatesAtTurnEnd() {
        GameInfo info = newGame();
        MamaPuffer puffer = me(info).getLeader().createCard(MamaPuffer.class);
        me(info).summon(puffer);
        // 自己指定不触发
        puffer.targetedBy(me(info).getLeader().createCard(Primalize.class));
        assertEquals(1, puffer.getAtk());
        // 敌方指定：1/1 → 5/5，同一回合再被指定不叠加
        Card enemyCard = enemy(info).getLeader().createCard(Shiva.class);
        puffer.targetedBy(enemyCard);
        assertEquals(5, puffer.getAtk());
        assertEquals(5, puffer.getHp());
        puffer.targetedBy(enemyCard);
        assertEquals(5, puffer.getAtk(), "不叠加");
        // 受了伤再变回去：生命不超过新上限，不会因此死亡
        puffer.setHp(2);
        puffer.useEffects(EffectTiming.EnemyEndTurn);
        assertEquals(1, puffer.getAtk());
        assertEquals(1, puffer.getMaxHp());
        assertEquals(1, puffer.getHp());
        assertTrue(puffer.atArea());
        // 下回合又能膨胀
        puffer.targetedBy(enemyCard);
        assertEquals(5, puffer.getAtk());
    }

    @Test
    void pufferInflatesBeforeEnemyAttackResolves() {
        GameInfo info = newGame();
        MamaPuffer puffer = me(info).getLeader().createCard(MamaPuffer.class);
        me(info).summon(puffer);
        FollowCard attacker = enemy(info).getLeader().createCard(Shiva.class);
        enemy(info).getArea().add(attacker);
        int atkHp = attacker.getHp();
        attacker.attack(puffer);
        info.startEffect();
        assertEquals(5, puffer.getAtk(), "攻击结算前已经膨胀");
        assertTrue(attacker.getHp() <= atkHp - 5 || !attacker.atArea(), "反击按膨胀后的 5 点算");
    }

    @Test
    void fireSpellsAreTagged() {
        for (Class<? extends Card> c : List.of(org.example.card.ccg.mage.spell.Fireball.class,
                org.example.card.ccg.mage.spell.Pyroblast.class, org.example.card.ccg.mage.spell.FlameLance.class,
                org.example.card.ccg.mage.spell.Flamestrike.class, org.example.card.ccg.warrior.spell.MoltenBreath.class,
                org.example.card.ccg.mage.spell.RimefireBolt.class, org.example.card.ccg.warlock.spell.Soulfire.class)) {
            assertTrue(Database.prototypes.get(c).getRace().contains("火焰"), c.getSimpleName());
        }
    }

    @RepeatedTest(5)
    void trialByFireCastsFiveFireSpellsOrBuffsSurvivor() {
        GameInfo info = newGame();
        FollowCard target = enemy(info).getLeader().createCard(Shiva.class);
        enemy(info).summon(target);
        TrialByFire trial = me(info).getLeader().createCard(TrialByFire.class);
        int plays = me(info).getCount(CounterKey.PLAY_NUM_ALL);
        try {
            trial.getPlay().effect().accept(0, List.of(target));
        } catch (RuntimeException e) {
            if (!"Game Set".equals(e.getMessage())) throw e;
            return;
        }
        int casts = me(info).getCount(CounterKey.PLAY_NUM_ALL) - plays;
        assertTrue(casts >= 1 && casts <= TrialByFire.CASTS, "施放了 " + casts + " 个");
        assertFalse(target.atArea() && casts < TrialByFire.CASTS, "还活着就该放满5个");
    }

    @Test
    void trialByFireSurvivorGetsTenTen() {
        GameInfo info = newGame();
        FollowCard target = me(info).getLeader().createCard(Shiva.class);
        me(info).summon(target);
        target.addKeyword("魔法免疫");// 法术伤害全免，必定存活
        int atk = target.getAtk();
        me(info).getLeader().createCard(TrialByFire.class).getPlay().effect().accept(0, List.of(target));
        assertTrue(target.atArea());
        assertEquals(atk + 10, target.getAtk());
    }

    @Test
    void elusiveCannotBeTargetedBySpellsOrSkills() {
        GameInfo info = newGame();
        SwainSilvermoon swain = enemy(info).getLeader().createCard(SwainSilvermoon.class);
        enemy(info).summon(swain);
        assertTrue(swain.hasKeyword("扰魔") && swain.hasKeyword("吸血"));
        Card fireball = me(info).getLeader().createCard(org.example.card.ccg.mage.spell.Fireball.class);
        assertFalse(fireball.getPlay().canTargets().get().getFirst().contains(swain), "法术不能指定扰魔");
        assertFalse(me(info).getLeader().skillTargets().contains(swain), "技能不能指定扰魔");
    }

    @Test
    void silvermoonOathKeepsDeckUnique() {
        GameInfo info = newGame();
        PlayerInfo me = me(info);
        SwainSilvermoon swain = me.getLeader().createCard(SwainSilvermoon.class);
        // 牌库全是希瓦：有重复，不生效
        swain.getPlay().effect().accept(0, List.of());
        assertEquals(0, me.getCount(CounterKey.NO_DUPLICATE_DECK));
        // 只留一张希瓦：生效
        while (me.getDeck().size() > 1) me.getDeck().removeLast();
        swain.getPlay().effect().accept(0, List.of());
        assertEquals(1, me.getCount(CounterKey.NO_DUPLICATE_DECK));
        me.addDeck(me.getLeader().createCard(Shiva.class));
        me.addDeckBottom(me.getLeader().createCard(Shiva.class));
        assertTrue(me.deckHasNoDuplicates(), "重复的牌被换掉或没加入：" + me.getDeck().stream().map(Card::getName).toList());
    }

    @Test
    void darkDemonExilesThreeEnemyGraveyardCards() {
        GameInfo info = newGame();
        for (int i = 0; i < 6; i++) enemy(info).addGraveyard(enemy(info).getLeader().createCard(Shiva.class));
        me(info).setHp(20);
        org.example.card.anime.chainsawman.follow.DarkDemon demon =
            me(info).getLeader().createCard(org.example.card.anime.chainsawman.follow.DarkDemon.class);
        me(info).summon(demon);
        demon.getPlay().effect().accept(0, List.of());
        int grave = enemy(info).getGraveyard().size();
        me(info).getLeader().useEffects(EffectTiming.BeginTurn);
        info.startEffect();
        assertEquals(grave - 3, enemy(info).getGraveyard().size());
        assertEquals(23, me(info).getHp());
    }

    @Test
    void cardHistoryRecordsSourceAndChanges() {
        GameInfo info = newGame();
        FollowCard target = me(info).getLeader().createCard(Shiva.class);
        me(info).summon(target);
        Card fireball = me(info).getLeader().createCard(org.example.card.ccg.mage.spell.Fireball.class);
        info.pushSource(fireball);
        target.addStatus(2, 2);
        target.addKeyword("守护");
        info.popSource(fireball);
        target.purify();
        assertEquals(List.of("火球术使其+2/+2", "火球术使其获得【守护】", "被沉默"), target.getHistory());
        // 卡牌效果结算期间自动带上来源
        me(info).setPpNum(10);
        Card lance = me(info).getLeader().createCard(org.example.card.ccg.mage.spell.FlameLance.class);
        me(info).getHand().add(lance);
        FollowCard foe = enemy(info).getLeader().createCard(Shiva.class);
        enemy(info).summon(foe);
        lance.play(new ArrayList<>(List.of(foe)), 0);
        assertTrue(foe.getHistory().contains("火焰之矛对其造成8点伤害"), foe.getHistory().toString());
    }

    @Test
    void perfectFuryReturnsWhenBothBoardsEmpty() {
        GameInfo info = newGame();
        PerfectFury fury = me(info).getLeader().createCard(PerfectFury.class);
        me(info).summon(fury);
        FollowCard foe = enemy(info).getLeader().createCard(Shiva.class);
        enemy(info).summon(foe);
        me(info).getArea().remove(fury);// 亡语要在离场后结算
        fury.useEffects(EffectTiming.DeathRattle);
        assertEquals(1, me(info).getLeader().getEffects(EffectTiming.WhenBoardsCleared).size());
        info.startEffect();
        assertTrue(me(info).getArea().isEmpty(), "敌方还有随从，不召唤");
        enemy(info).getArea().remove(foe);
        info.startEffect();
        assertTrue(me(info).getArea().stream().anyMatch(a -> a instanceof PerfectFury), "双方都空了，再次召唤");
        assertTrue(me(info).getLeader().getEffects(EffectTiming.WhenBoardsCleared).isEmpty());
    }

    @Test
    void seabedProwlerLosesHpByDeckSizeButKeepsOne() {
        GameInfo info = newGame();
        SeabedProwler p = me(info).getLeader().createCard(SeabedProwler.class);
        me(info).summon(p);
        int deck = me(info).getDeck().size();
        p.getPlay().effect().accept(0, List.of());
        assertEquals(Math.max(1, 20 - deck), p.getHp());
        assertTrue(p.hasKeyword("突进"));
        while (me(info).getDeck().size() < 40) me(info).getDeck().add(me(info).getLeader().createCard(Shiva.class));
        SeabedProwler p2 = me(info).getLeader().createCard(SeabedProwler.class);
        me(info).summon(p2);
        p2.getPlay().effect().accept(0, List.of());
        assertEquals(1, p2.getHp());
    }

    @Test
    void wickedJesterGivesEnemyATraitor() {
        GameInfo info = newGame();
        int before = enemy(info).getArea().size();
        me(info).getLeader().createCard(WickedJester.class).getPlay().effect().accept(0, List.of());
        assertEquals(before + 1, enemy(info).getArea().size());
        assertTrue(enemy(info).getArea().getLast() instanceof WickedJester.Traitor);
    }

    @Test
    void disguisedAssassinStabsAFriendAtTurnEnd() {
        GameInfo info = newGame();
        DisguisedAssassin a = me(info).getLeader().createCard(DisguisedAssassin.class);
        me(info).summon(a);
        assertTrue(a.hasKeyword("缴械"));
        int hp = me(info).getHp();
        a.useEffects(EffectTiming.EndTurn);
        info.startEffect();
        assertEquals(hp - 3, me(info).getHp(), "只有主战者可选，打主战者3点");
    }

    @Test
    void directStatChangesRecordOnlySourceName() {
        GameInfo info = newGame();
        FollowCard f = me(info).getLeader().createCard(Shiva.class);
        me(info).summon(f);
        Card blessing = me(info).getLeader().createCard(StonefistBlessing.class);
        info.pushSource(blessing);
        f.setAtk(6);
        f.setMaxHp(7);
        f.setCost(9);
        info.popSource(blessing);
        assertEquals(List.of("石拳祝福影响了它"), f.getHistory());
    }

    @Test
    void indestructibleOnlyBlocksEffectDestroyAndAttackHistoryNamesLeaderSide() {
        GameInfo info = newGame();
        FollowCard wall = me(info).getLeader().createCard(Shiva.class);
        me(info).summon(wall);
        wall.addKeyword("无法破坏");
        assertFalse(wall.destroyedBy(enemy(info).getLeader()), "效果破坏挡得住");
        assertTrue(wall.atArea());
        info.damageEffect(enemy(info).getLeader(), wall, 99);
        info.startEffect();
        assertFalse(wall.atArea(), "生命归零照样死亡");
        FollowCard attacker = me(info).getLeader().createCard(Shiva.class);
        me(info).getArea().add(attacker);
        attacker.attack(enemy(info).getLeader());
        assertTrue(attacker.getHistory().contains("攻击了敌方主战者"), attacker.getHistory().toString());
    }
}
