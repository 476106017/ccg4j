package org.example.game;

import org.example.card.AreaCard;
import org.example.card.FollowCard;
import org.example.constant.EffectTiming;

import java.util.function.BiConsumer;
import java.util.function.Predicate;

/**
 * 光环：“若此卡在场上，我方（符合条件的）随从拥有【时机：效果】”。
 * <p>
 * 效果不挂到随从身上，而是随从结算该时机时，由 {@link FollowCard#getEffects(EffectTiming)}
 * 现场收集己方在场卡牌的光环。来源离场、随从离场/回手/易主/变身后自然失效，不需要记录和摘除。
 *
 * @param source 光环来源（必须在场才生效）
 * @param target 哪些随从获得效果（随从与来源同一方）
 * @param timing 赋予的效果时机
 * @param mark   前端在随从描述里显示的说明，如“交战时：对交战对象造成1点伤害”
 * @param action 效果：(获得效果的随从, 时机参数)
 */
public record Aura(AreaCard source, Predicate<FollowCard> target, EffectTiming timing, String mark,
                   BiConsumer<FollowCard, Object> action) {

    public boolean appliesTo(FollowCard follow) {
        return source.atArea() && follow.atArea() && source.getOwner() == follow.getOwner() && target.test(follow);
    }

    public Effect effectFor(FollowCard follow) {
        return new Effect(source, follow, timing, obj -> action.accept(follow, obj));
    }
}
