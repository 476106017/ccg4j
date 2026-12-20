package org.example.game;

import com.google.gson.Gson;
import com.google.gson.JsonObject;
import org.example.card.Card;
import org.example.card.FollowCard;
import org.example.card.anime.deathnote.equipment.DeathNote;
import org.example.card.ccg.druid.spell.MiracleGrowth;
import org.example.card.ccg.fairy.spell.ForestGenesis;
import org.example.card.dota.follow.ShadowShaman;
import org.example.constant.EffectTiming;
import org.example.card.ccg.neutral.ThePlayer;
import org.example.card.ccg.shaman.follow.Shiva;
import org.example.system.GsonConfig;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.example.constant.CounterKey.BLOCK;
import static org.junit.jupiter.api.Assertions.*;

/** 回归测试：复制卡牌丢失效果、主战者格挡不扣减、装备信息不下发 */
class CardBugRegressionTest {

    private GameInfo newGame() {
        GameInfo info = new GameInfo("test-room");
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

    @Test
    void copiedCardKeepsPlayEffect() {
        GameInfo info = newGame();
        PlayerInfo me = info.getPlayerInfos()[0];
        Card original = me.getLeader().createCard(MiracleGrowth.class);
        Card copy = original.copyBy(me);
        assertNotNull(copy.getPlay(), "复制出来的奇迹生长应当有出牌效果（月光指引的复制品打出后什么都没发生）");
    }

    @Test
    void leaderBlockIsConsumed() {
        GameInfo info = newGame();
        PlayerInfo me = info.getPlayerInfos()[0];
        PlayerInfo enemy = info.getPlayerInfos()[1];
        enemy.count(BLOCK, 5);
        int hp = enemy.getLeader().getHp();
        new Damage(me.getLeader(), enemy.getLeader(), 3).apply();
        assertEquals(2, enemy.getCount(BLOCK), "格挡应当扣掉 3 点");
        assertEquals(hp, enemy.getLeader().getHp());
        new Damage(me.getLeader(), enemy.getLeader(), 3).apply();
        assertEquals(0, enemy.getCount(BLOCK));
        assertEquals(hp - 1, enemy.getLeader().getHp(), "格挡用完后剩余伤害打到主战者");
    }

    @Test
    void equipmentInfoIsSerialized() {
        GameInfo info = newGame();
        PlayerInfo me = info.getPlayerInfos()[0];
        FollowCard f = me.getLeader().createCard(Shiva.class);
        me.summon(f);
        DeathNote note = me.getLeader().createCard(DeathNote.class);
        f.equip(note);
        f.refreshEquipmentInfo();
        Gson gson = new GsonConfig().gson();
        JsonObject json = gson.toJsonTree(f).getAsJsonObject();
        assertTrue(json.has("equipmentInfo"), "随从 JSON 应当带装备摘要");
        assertEquals(note.getName(), json.getAsJsonObject("equipmentInfo").get("name").getAsString());
        assertEquals("EQUIP", json.getAsJsonObject("equipmentInfo").get("TYPE").getAsString());
    }

    @Test
    void followerWithNonPositiveHpLeavesBoardAfterSettle() {
        GameInfo info = newGame();
        PlayerInfo me = info.getPlayerInfos()[0];
        FollowCard f = me.getLeader().createCard(Shiva.class);
        me.summon(f);
        // 模拟连锁被截断后破坏事件被清空：随从生命值已经≤0 但还在场上
        f.setHp(-3);
        info.startEffect();
        assertFalse(f.atArea(), "生命值≤0 的随从结算后应当离场（截图里出现了 -3 血的永恒树苗）");
        assertTrue(me.getGraveyard().contains(f));
    }

    @Test
    void eternalBloomLeavingWithEmptyEnemyBoard() {
        GameInfo info = newGame();
        PlayerInfo me = info.getPlayerInfos()[0];
        FollowCard bloom = me.getLeader().createCard(ForestGenesis.EternalBloom.class);
        FollowCard seedling = me.getLeader().createCard(ForestGenesis.EternalSeedling.class);
        me.summon(bloom);
        me.summon(seedling);
        int hand = me.getHand().size();
        assertTrue(info.getPlayerInfos()[1].getArea().isEmpty());
        bloom.death();
        assertDoesNotThrow(info::startEffect, "对手场上没有随从时永恒之花离场效果不应越界");
        assertFalse(seedling.atArea(), "场上的植物应当被摧毁");
        assertTrue(me.getHand().size() > hand, "每摧毁1张植物抽1张牌");
    }

    /** 妖术：目标变成 1/1 绵羊；绵羊活到施法者下回合开始就变回原随从 */
    @Test
    void voodooSheepRevertsIfAlive() {
        GameInfo info = newGame();
        PlayerInfo me = info.getPlayerInfos()[0];
        PlayerInfo enemy = info.getPlayerInfos()[1];
        FollowCard big = enemy.getLeader().createCard(Shiva.class);
        enemy.summon(big);
        Card voodoo = me.getLeader().createCard(ShadowShaman.Voodoo.class);
        voodoo.getPlay().effect().accept(0, List.of(big));
        FollowCard sheep = enemy.getAreaFollowsAsFollow().get(0);
        assertEquals("绵羊", sheep.getName());
        assertEquals(1, sheep.getAtk());
        assertEquals(1, sheep.getHp(), "绵羊应当是 1/1，不继承原随从的生命值");
        me.getLeader().useEffects(EffectTiming.BeginTurn);
        info.startEffect();
        assertTrue(big.atArea(), "绵羊存活：回合开始时变回原随从");
        assertFalse(sheep.atArea());
        // 只触发一次
        assertTrue(me.getLeader().getEffects().stream().noneMatch(e -> e.getParent() == voodoo));
    }

    @Test
    void voodooSheepKilledDoesNotRevert() {
        GameInfo info = newGame();
        PlayerInfo me = info.getPlayerInfos()[0];
        PlayerInfo enemy = info.getPlayerInfos()[1];
        FollowCard big = enemy.getLeader().createCard(Shiva.class);
        enemy.summon(big);
        Card voodoo = me.getLeader().createCard(ShadowShaman.Voodoo.class);
        voodoo.getPlay().effect().accept(0, List.of(big));
        FollowCard sheep = enemy.getAreaFollowsAsFollow().get(0);
        new Damage(me.getLeader(), sheep, 1).apply();
        assertFalse(sheep.atArea(), "1 点伤害就能击杀绵羊");
        me.getLeader().useEffects(EffectTiming.BeginTurn);
        info.startEffect();
        assertFalse(big.atArea(), "绵羊被击杀后原随从不应回来");
        assertTrue(enemy.getAreaFollowsAsFollow().isEmpty());
    }

    @Test
    void transformMissingCardDoesNotThrow() {
        GameInfo info = newGame();
        PlayerInfo me = info.getPlayerInfos()[0];
        FollowCard ghost = me.getLeader().createCard(Shiva.class);   // 不在任何区域
        assertDoesNotThrow(() -> info.transform(ghost, me.getLeader().createCard(Shiva.class)));
    }
}
