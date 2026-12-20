package org.example.game;

import org.example.card.Card;
import org.example.card.HiddenCards;
import org.example.card.anime.deathnote.equipment.DeathNote;
import org.example.card.ccg.nemesis.spell.Biofabrication;
import org.example.card.ccg.shaman.follow.Shiva;
import org.example.card.chs.Damnation;
import org.example.card.chs.LiterallyUnplayable;
import org.example.card.paripi.follow.CallingOtaku;
import org.example.card.ccg.sts.spell.Strike;
import org.example.system.Database;
import org.example.system.StartInit;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/** 隐藏卡：不进随机池和发现池 */
class HiddenCardTest {

    @BeforeAll
    static void load() throws Exception {
        new StartInit().run();
    }

    @Test
    void packageAndClassMarks() {
        assertTrue(HiddenCards.isHidden(CallingOtaku.class), "派对咖子包");
        assertTrue(HiddenCards.isHidden(DeathNote.class), "死亡笔记子包");
        assertTrue(HiddenCards.isHidden(Strike.class), "杀戮尖塔");
        assertTrue(HiddenCards.isHidden(Biofabrication.class), "单卡注解");
        assertFalse(HiddenCards.isHidden(Shiva.class));
        assertFalse(HiddenCards.isHidden(Damnation.class), "chs 包有 package-info 但没有隐藏");
        assertFalse(HiddenCards.isHidden(LiterallyUnplayable.AceHunter.class), "衍生物跟随外部卡");
        assertTrue(Database.getPrototype(CallingOtaku.class).isHidden());
    }

    @Test
    void randomPoolsSkipHiddenButSpecificSearchStillWorks() {
        List<Card> pool = Database.getPrototypeBy(c -> true, 10000);
        assertFalse(pool.isEmpty());
        assertTrue(pool.stream().noneMatch(Card::isHidden), "发现/随机生成不出隐藏卡");
        // 条件只能匹配隐藏卡时照旧返回（专门找某张卡）
        Card otaku = Database.getPrototypeBy(c -> c instanceof CallingOtaku);
        assertNotNull(otaku);
    }
}
