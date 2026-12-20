package org.example.game;

import org.example.card.AreaCard;
import org.example.constant.EffectTiming;

import java.util.function.Consumer;
import java.util.function.Predicate;

/**
 * 主战者光环：“只要此卡在场上，（某一方的）主战者拥有【时机：效果】”。
 * <p>
 * 不往主战者身上挂效果，而是主战者结算时机时由 {@link Leader#getEffects(EffectTiming)} 现场收集，
 * 来源离场即失效；同名卡同时在场各自生效（原来 addEffect 的“不能叠加”会让第二张白放，
 * 第一张离场后第二张还在场却没有效果），主战者状态提示也按在场来源显示，不会残留。
 *
 * @param source    光环来源（必须在场才生效）
 * @param side      作用于哪一方的主战者（相对来源）
 * @param timing    时机
 * @param canEffect 生效条件（参数为时机参数）
 * @param action    效果（参数为时机参数）
 */
public record LeaderAura(AreaCard source, Aura.Side side, EffectTiming timing,
                         Predicate<Object> canEffect, Consumer<Object> action) {

    public boolean appliesTo(Leader leader) {
        if (!source.atArea()) return false;
        boolean same = source.getOwner() == leader.getOwner();
        return switch (side) {
            case OWN -> same;
            case ENEMY -> !same;
            case BOTH -> true;
        };
    }

    public Effect effectFor(Leader leader) {
        return new Effect(source, leader, timing, canEffect, action);
    }
}
