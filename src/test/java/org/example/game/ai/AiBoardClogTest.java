package org.example.game.ai;

import org.example.card.AreaCard;
import org.example.card.Card;
import org.example.card.FollowCard;
import org.example.card.ccg.neutral.ThePlayer;
import org.example.card.ccg.shaman.follow.Shiva;
import org.example.card.chs.LiterallyUnplayable;
import org.example.game.GameInfo;
import org.example.game.PlayerDeck;
import org.example.game.PlayerInfo;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/** 练习 AI 防卡场：护符上限、0 攻随从上限 */
class AiBoardClogTest {

    private GameInfo newGame() {
        GameInfo info = new GameInfo("ai-clog-room");
        List<Class<? extends Card>> deck = new ArrayList<>();
        for (int i = 0; i < 30; i++) deck.add(Shiva.class);
        PlayerDeck d0 = new PlayerDeck();
        d0.setLeaderClass(ThePlayer.class);
        d0.setActiveDeck(new ArrayList<>(deck.stream().map(Class::getName).toList()));
        PlayerDeck d1 = new PlayerDeck();
        d1.setLeaderClass(ThePlayer.class);
        d1.setActiveDeck(new ArrayList<>(deck.stream().map(Class::getName).toList()));
        info.zeroTurnWithDecks(null, d0, "AI", null, d1, "P");
        return info;
    }

    private static FollowCard follow(PlayerInfo p, int atk, boolean guard) {
        FollowCard f = p.getLeader().createCard(Shiva.class);
        f.setAtk(atk);
        if (guard) f.addKeyword("守护");
        return f;
    }

    @Test
    void amuletCapIsThree() {
        GameInfo info = newGame();
        PlayerInfo ai = info.getPlayerInfos()[0];
        for (int i = 0; i < 3; i++) {
            Card a = ai.getLeader().createCard(LiterallyUnplayable.class);
            assertFalse(BorderlandAiController.wouldClogBoard(ai, a), "第" + (i + 1) + "张可以放");
            ai.getArea().add((AreaCard) a);
        }
        assertTrue(BorderlandAiController.wouldClogBoard(ai, ai.getLeader().createCard(LiterallyUnplayable.class)));
    }

    @Test
    void zeroAtkLimitFollowsEnemyThreat() {
        GameInfo info = newGame();
        PlayerInfo enemy = info.getPlayerInfos()[1];
        assertEquals(0, BorderlandAiController.zeroAtkLimit(List.of()));
        assertEquals(1, BorderlandAiController.zeroAtkLimit(List.of(follow(enemy, 3, false))));
        assertEquals(2, BorderlandAiController.zeroAtkLimit(List.of(follow(enemy, 3, false), follow(enemy, 2, false))));
        assertEquals(3, BorderlandAiController.zeroAtkLimit(List.of(follow(enemy, 9, false))));
        // 有守护时只看守护：1 攻守护 + 9 攻普通随从 → 按 1 算
        assertEquals(1, BorderlandAiController.zeroAtkLimit(List.of(follow(enemy, 1, true), follow(enemy, 9, false))));
        // 0 攻守护 → 没有威胁
        assertEquals(0, BorderlandAiController.zeroAtkLimit(List.of(follow(enemy, 0, true), follow(enemy, 9, false))));
    }

    @Test
    void zeroAtkFollowerBlockedWhenAtLimit() {
        GameInfo info = newGame();
        PlayerInfo ai = info.getPlayerInfos()[0];
        PlayerInfo enemy = info.getPlayerInfos()[1];
        enemy.getArea().add(follow(enemy, 3, false));   // 威胁 3 → 上限 1
        FollowCard wall1 = follow(ai, 0, false);
        assertFalse(BorderlandAiController.wouldClogBoard(ai, wall1));
        ai.getArea().add(wall1);
        assertTrue(BorderlandAiController.wouldClogBoard(ai, follow(ai, 0, false)), "第 2 张 0 攻卡不放");
        assertFalse(BorderlandAiController.wouldClogBoard(ai, follow(ai, 2, false)), "有攻击力的随从不受限");
    }
}
