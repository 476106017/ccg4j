package org.example.game;

import org.example.card.AreaCard;
import org.example.card.FollowCard;
import org.example.constant.EffectTiming;

import java.util.function.BiConsumer;
import java.util.function.Predicate;

/**
 * 光环：“若此卡在场上，（某一方的、符合条件的）随从拥有【关键词】或【时机：效果】”。
 * <p>
 * 光环不改随从本身：随从结算时机时由 {@link FollowCard#getEffects(EffectTiming)} 收集效果光环，
 * 判断关键词时由 {@link FollowCard#hasKeyword(String)} 收集关键词光环。
 * 来源离场、随从离场/回手/易主/变身后自然失效，不需要记录和摘除。
 *
 * @param source  光环来源（必须在场才生效）
 * @param side    作用于哪一方的随从（相对来源）
 * @param target  哪些随从获得（不要在这里调用随从的 hasKeyword，会递归回来）
 * @param keyword 赋予的关键词；为 null 时是效果光环
 * @param timing  效果光环的时机
 * @param mark    效果光环在随从描述里显示的说明，如“交战时：对交战对象造成1点伤害”
 * @param action  效果光环的效果：(获得效果的随从, 时机参数)
 */
public record Aura(AreaCard source, Side side, Predicate<FollowCard> target, String keyword,
                   EffectTiming timing, String mark, BiConsumer<FollowCard, Object> action) {

    public enum Side { OWN, ENEMY, BOTH }

    public static Aura effect(AreaCard source, Side side, Predicate<FollowCard> target, EffectTiming timing,
                              String mark, BiConsumer<FollowCard, Object> action) {
        return new Aura(source, side, target, null, timing, mark, action);
    }

    public static Aura keyword(AreaCard source, Side side, Predicate<FollowCard> target, String keyword) {
        return new Aura(source, side, target, keyword, null, null, null);
    }

    public boolean isKeyword() {
        return keyword != null;
    }

    public boolean appliesTo(FollowCard follow) {
        if (!source.atArea() || !follow.atArea()) return false;
        boolean same = source.getOwner() == follow.getOwner();
        boolean sideOk = switch (side) {
            case OWN -> same;
            case ENEMY -> !same;
            case BOTH -> true;
        };
        return sideOk && target.test(follow);
    }

    public Effect effectFor(FollowCard follow) {
        return new Effect(source, follow, timing, obj -> action.accept(follow, obj));
    }
}
