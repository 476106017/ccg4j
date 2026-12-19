package org.example.game;

import com.google.gson.Gson;
import com.google.gson.JsonObject;
import org.example.card.Card;
import org.example.card.FollowCard;
import org.example.card.anime.deathnote.equipment.DeathNote;
import org.example.card.ccg.druid.spell.MiracleGrowth;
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
        d0.setActiveDeck(new ArrayList<>(deck));
        PlayerDeck d1 = new PlayerDeck();
        d1.setLeaderClass(ThePlayer.class);
        d1.setActiveDeck(new ArrayList<>(deck));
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
}
