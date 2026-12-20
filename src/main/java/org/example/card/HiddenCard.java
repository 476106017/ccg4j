package org.example.card;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * 隐藏卡：非常依赖特定体系（派对热度、死亡笔记、创造物……）或很难单独使用的卡。
 * 不会出现在随机套牌、发现和各种“随机生成一张卡”的卡池里；收藏、手动组卡、预设套牌、卡包不受影响。
 * <p>
 * 可以标在单张卡的类上，也可以标在 package-info.java 上，对该包及其子包里的全部卡生效。
 */
@Retention(RetentionPolicy.RUNTIME)
@Target({ElementType.TYPE, ElementType.PACKAGE})
public @interface HiddenCard {
    /** 隐藏理由 */
    String value() default "";
}
