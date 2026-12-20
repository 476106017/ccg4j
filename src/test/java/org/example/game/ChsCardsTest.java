package org.example.game;

import com.google.gson.JsonObject;
import org.example.card.Card;
import org.example.card.FollowCard;
import org.example.card.ccg.neutral.ThePlayer;
import org.example.card.ccg.shaman.follow.Shiva;
import org.example.card.chs.*;
import org.example.constant.EffectTiming;
import org.example.system.GsonConfig;
import org.example.system.StartInit;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/** r/customhearthstone 自制卡 */
class ChsCardsTest {

    @BeforeAll
    static void loadPrototypes() throws Exception {
        new StartInit().run();   // 随机变形、黑暗之门要用到全部卡牌原型
    }

    private GameInfo newGame() {
        GameInfo info = new GameInfo("chs-room");
        List<Class<? extends Card>> deck = new ArrayList<>();
        for (int i = 0; i < 30; i++) deck.add(Shiva.class);
        PlayerDeck d0 = new PlayerDeck();
        d0.setLeaderClass(ThePlayer.class);
        d0.setActiveDeck(new ArrayList<>(deck.stream().map(Class::getName).toList()));
        PlayerDeck d1 = new PlayerDeck();
        d1.setLeaderClass(ThePlayer.class);
        d1.setActiveDeck(new ArrayList<>(deck.stream().map(Class::getName).toList()));
        info.zeroTurnWithDecks(null, d0, "A", null, d1, "B");
        info.getPlayerInfos()[0].setStep(0);
        info.getPlayerInfos()[1].setStep(0);
        return info;
    }

    private static PlayerInfo me(GameInfo i) { return i.getPlayerInfos()[0]; }
    private static PlayerInfo enemy(GameInfo i) { return i.getPlayerInfos()[1]; }

    @Test
    void sickGrowthDrawsThenLocksDrawAndPpGrowth() {
        GameInfo info = newGame();
        PlayerInfo me = me(info);
        me.setPpMax(2);
        me.setPpNum(2);
        int hand = me.getHand().size();
        Card c = me.getLeader().createCard(SickGrowth.class);
        c.getPlay().effect().accept(0, List.of());
        assertEquals(hand + 3, me.getHand().size());
        assertEquals(5, me.getPpMax());
        assertEquals(5, me.getPpNum());
        assertEquals(3, me.getNoDrawTurns());
        // 模拟之后的回合开始：锁住时抽牌无效
        me.setDrawLocked(true);
        assertTrue(me.draw(1).isEmpty());
        assertEquals(hand + 3, me.getHand().size());
    }

    @Test
    void damnationSingleAndWipe() {
        GameInfo info = newGame();
        FollowCard a = me(info).getLeader().createCard(Shiva.class);
        FollowCard b = enemy(info).getLeader().createCard(Shiva.class);
        b.addKeyword("复生");
        me(info).summon(a);
        enemy(info).summon(b);
        Card d = me(info).getLeader().createCard(Damnation.class);
        assertFalse(d.choiceNeedsTarget(2));
        // PP 不够时选②，只破坏选中的随从
        me(info).setPpNum(0);
        d.getPlay().effect().accept(2, List.of(a));
        assertFalse(a.atArea());
        assertTrue(b.atArea());
        // PP 够时选②：全部破坏、扣 4PP、复生失效
        FollowCard a2 = me(info).getLeader().createCard(Shiva.class);
        me(info).summon(a2);
        me(info).setPpMax(10);
        me(info).setPpNum(5);
        d.getPlay().effect().accept(2, List.of());
        assertEquals(1, me(info).getPpNum());
        assertTrue(me(info).getAreaFollowsAsFollow().isEmpty());
        assertTrue(enemy(info).getAreaFollowsAsFollow().isEmpty(), "复生被去掉，不会回场");
        // 抉择选项会下发给客户端
        JsonObject json = new GsonConfig().gson().toJsonTree(d).getAsJsonObject();
        assertEquals(2, json.getAsJsonArray("choices").size());
    }

    @Test
    void hugeChopperGivesTwoDeckCardsToEnemy() {
        GameInfo info = newGame();
        int deck = me(info).getDeck().size();
        int enemyHand = enemy(info).getHand().size();
        FollowCard chopper = me(info).getLeader().createCard(HugeChopper.class);
        chopper.getPlay().effect().accept(0, List.of());
        me(info).autoDiscover();
        assertEquals(deck - 2, me(info).getDeck().size());
        assertEquals(enemyHand + 2, enemy(info).getHand().size());
        assertTrue(enemy(info).getHand().stream().allMatch(c -> c.getOwner() == 1));
    }

    @Test
    void literallyUnplayableTriggersOnBigSummon() {
        // 测试里双方都没有连接，getEnemy() 按连接查找只对 0 号玩家可靠，所以护符放在 1 号玩家这边
        GameInfo info = newGame();
        PlayerInfo owner = enemy(info);
        PlayerInfo summoner = me(info);
        LiterallyUnplayable trap = owner.getLeader().createCard(LiterallyUnplayable.class);
        owner.summon(trap);
        summoner.summon(summoner.getLeader().createCard(Shiva.class));   // 5 攻，不触发
        assertTrue(trap.atArea());
        FollowCard big = summoner.getLeader().createCard(HugeChopper.class);  // 7 攻
        summoner.summon(big);
        assertFalse(trap.atArea());
        Card ace = owner.getHand().get(owner.getHand().size() - 1);
        assertEquals("王牌猎人", ace.getName());
        assertEquals(1, ace.getCost());
        ace.getPlay().effect().accept(0, List.of(big));
        assertFalse(big.atArea());
    }

    @Test
    void pointlessMutationKeepsCostAndEchoes() {
        GameInfo info = newGame();
        FollowCard target = enemy(info).getLeader().createCard(Shiva.class);
        enemy(info).summon(target);
        Card m = me(info).getLeader().createCard(PointlessMutation.class);
        m.getPlay().effect().accept(0, List.of(target));
        assertFalse(target.atArea());
        FollowCard now = enemy(info).getAreaFollowsAsFollow().get(0);
        assertEquals(8, now.getCost(), "先+1再-1，费用不变");
        PointlessMutation copy = (PointlessMutation) me(info).getHand().get(me(info).getHand().size() - 1);
        assertTrue(copy.isEcho());
        copy.useEffects(EffectTiming.EndTurnAtHand);
        assertFalse(me(info).getHand().contains(copy), "回响复制回合结束时消失");
    }

    @Test
    void darkPortalSummonsChargeFollowersUpToTen() {
        GameInfo info = newGame();
        DarkPortal portal = me(info).getLeader().createCard(DarkPortal.class);
        me(info).summon(portal);
        portal.useEffects(EffectTiming.BeginTurn);
        info.startEffect();
        List<FollowCard> fs = me(info).getAreaFollowsAsFollow();
        assertFalse(fs.isEmpty());
        int total = 0;
        for (FollowCard f : fs) {
            total += protoCost(f);
        }
        assertTrue(total <= 10, "总费用不超过 10，实际 " + total);
    }

    private static int protoCost(FollowCard f) {
        return ((Card) f.prototype()).getCost();
    }
}
