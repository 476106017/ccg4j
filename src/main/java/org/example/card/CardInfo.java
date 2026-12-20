package org.example.card;

import org.example.constant.CardRarity;

import java.lang.annotation.*;

/**
 * 卡牌的基础属性（印在卡面上的初始值）。
 * <p>
 * 卡牌创建时由 {@link Card} / {@link FollowCard} 读入对应字段；对局中的变化（改费、加攻、变形等）
 * 都改字段，不影响注解。没写的项取默认值。
 *
 * <pre>
 * &#64;CardInfo(name = "链锯恶魔", job = "链锯人", race = {"恶魔"}, rarity = CardRarity.SILVER,
 *           cost = 1, atk = 1, hp = 3, mark = "战吼：……")
 * public class ChainsawMan extends FollowCard { ... }
 * </pre>
 */
@Retention(RetentionPolicy.RUNTIME)
@Target(ElementType.TYPE)
@Documented
public @interface CardInfo {
    String name();
    String job() default "";
    String[] race() default {};
    CardRarity rarity() default CardRarity.BRONZE;
    int cost() default 0;
    /** 仅随从 */
    int atk() default 0;
    /** 仅随从 */
    int hp() default 0;
    String mark() default "";
    String subMark() default "";
}
