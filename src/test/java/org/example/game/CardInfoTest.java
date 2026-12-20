package org.example.game;

import org.example.card.Card;
import org.example.card.CardInfo;
import org.example.card.EquipmentCard;
import org.example.card.FollowCard;
import org.example.card.anime.chainsawman.follow.ChainsawMan;
import org.junit.jupiter.api.Test;
import org.reflections.Reflections;

import java.lang.reflect.Field;
import java.lang.reflect.Modifier;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

/** 卡牌基础属性来自 @CardInfo */
class CardInfoTest {

    private static final Set<String> BASE_FIELDS = Set.of("name", "job", "race", "rarity", "cost", "mark", "subMark", "atk", "hp");

    @Test
    void everyConcreteCardHasCardInfoAndNoShadowFields() {
        List<String> problems = new ArrayList<>();
        for (Class<? extends Card> c : new Reflections("org.example.card").getSubTypesOf(Card.class)) {
            if (Modifier.isAbstract(c.getModifiers())) continue;
            // 数据驱动卡的属性在运行时从 JSON 读取，不用注解
            if (c.getName().startsWith("org.example.card.data.")) continue;
            CardInfo ci = c.getAnnotation(CardInfo.class);
            if (ci == null || ci.name().isBlank()) problems.add(c.getName() + " 缺少 @CardInfo(name)");
            // 子类再声明同名字段会遮住基类字段，Gson 序列化直接报错
            for (Class<?> k = c; k != Card.class && k != FollowCard.class && k != Object.class; k = k.getSuperclass()) {
                if (k.getPackageName().equals("org.example.card")) break;
                for (Field f : k.getDeclaredFields()) {
                    if (BASE_FIELDS.contains(f.getName()) && !Modifier.isStatic(f.getModifiers())) {
                        problems.add(c.getName() + " 又声明了字段 " + f.getName());
                    }
                }
            }
        }
        assertTrue(problems.isEmpty(), String.join("\n", problems));
    }

    @Test
    void annotationValuesAreReadIntoFields() throws Exception {
        ChainsawMan man = new ChainsawMan();
        assertEquals("链锯恶魔", man.getName());
        assertEquals("链锯人", man.getJob());
        assertEquals(List.of("恶魔"), man.getRace());
        assertEquals(1, man.getCost());
        assertEquals(1, man.getAtk());
        assertEquals(3, man.getHp());
        man.setCost(5);   // 运行时改费只改字段
        assertEquals(1, ChainsawMan.class.getAnnotation(CardInfo.class).cost());

        assertEquals(1, man.getBaseAtk());
        assertEquals(3, man.getBaseMaxHp());
        assertEquals(3, man.getMaxHp(), "maxHp 在构造时就等于注解生命");

        // 直接 new 出来召唤（不走 init）也有正确的 1/1
        FollowCard recruit = new org.example.card.ccg.neutral.leader.Reinforcements.SilverHandRecruit();
        assertEquals(1, recruit.getAtk());
        assertEquals(1, recruit.getHp());
        assertEquals(1, recruit.getMaxHp());

        EquipmentCard mode = new ChainsawMan.ChainsawMode();
        assertEquals(List.of("装备", "灵魂绑定"), mode.getRace());
    }
}
