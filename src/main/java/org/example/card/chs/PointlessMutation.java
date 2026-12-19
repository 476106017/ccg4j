package org.example.card.chs;

import lombok.Getter;
import lombok.Setter;
import org.example.card.Card;
import org.example.card.FollowCard;
import org.example.card.SpellCard;
import org.example.constant.CardRarity;
import org.example.constant.EffectTiming;
import org.example.game.Effect;
import org.example.game.Play;
import org.example.system.util.Lists;

import java.util.List;

/** 无意义异变（r/customhearthstone） */
@Getter
@Setter
public class PointlessMutation extends SpellCard {
    private CardRarity rarity = CardRarity.SILVER;
    public Integer cost = 1;
    public String name = "无意义异变";
    public String job = "中立";
    private List<String> race = Lists.ofStr();
    public String mark = """
        回响（打出后将1张复制加入手牌，复制在回合结束时消失）
        将1个随从变成费用+1的随机随从，再变成费用-1的随机随从
        """;
    public String subMark = "";
    /** 回响产生的复制：回合结束时还在手牌就消失 */
    private transient boolean echo = false;

    public void init() {
        getKeywords().add("回响");
        setPlay(new Play(() -> ChsUtil.allFollows(this), true, obj -> {
            if (obj instanceof FollowCard f) {
                FollowCard up = mutate(f, f.getCost() + 1);
                if (up != null) mutate(up, up.getCost() - 1);
            }
            PointlessMutation copy = createCard(PointlessMutation.class);
            copy.setEcho(true);
            ownerPlayer().addHand(copy);
        }));
        addEffects(new Effect(this, this, EffectTiming.EndTurnAtHand, obj -> {
            if (echo && ownerPlayer().getHand().remove(this)) {
                info.msg(getNameWithOwner() + "的回响复制消失了");
            }
        }));
    }

    /** 变成指定费用的随机随从；没有这个费用的随从或变身被挡下时返回 null */
    private FollowCard mutate(FollowCard from, int cost) {
        if (!from.atArea()) return null;
        List<Class<? extends Card>> pool = ChsUtil.followPool(p -> p.getCost() == cost);
        if (pool.isEmpty()) return null;
        FollowCard to = (FollowCard) ChsUtil.createFor(this, from, Lists.randOf(pool));
        getInfo().transform(from, to);
        return to.atArea() ? to : null;
    }
}
