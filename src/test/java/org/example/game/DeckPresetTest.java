package org.example.game;

import org.example.card.Card;
import org.example.constant.DeckPreset;
import org.example.system.Database;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.*;

/** 预设套牌：40 张、同名最多 3 张、不含衍生物 */
class DeckPresetTest {

    @Test
    void presetsAreFortyCardsWithAtMostThreeCopies() {
        DeckPreset.decks.forEach((name, cards) -> {
            if (name.equals("test")) return;   // 调试用套牌
            assertEquals(40, cards.size(), name + " 的张数");
            Map<Class<? extends Card>, Long> counts = cards.stream()
                .collect(Collectors.groupingBy(Function.identity(), Collectors.counting()));
            counts.forEach((cls, n) -> assertTrue(n <= 3, name + " 里 " + cls.getSimpleName() + " 有 " + n + " 张"));
            for (Class<? extends Card> cls : cards) {
                assertNull(cls.getEnclosingClass(), name + " 混入了衍生物 " + cls.getName());
                assertNotNull(Database.getPrototype(cls).getName());
            }
        });
        assertFalse(DeckPreset.describe().isEmpty());
    }
}
