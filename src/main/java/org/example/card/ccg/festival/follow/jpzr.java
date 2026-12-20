package org.example.card.ccg.festival.follow;

import lombok.Getter;
import lombok.Setter;
import org.example.card.CardInfo;
import org.example.card.Card;
import org.example.card.FollowCard;
import org.example.constant.EffectTiming;
import org.example.game.Effect;
import org.example.system.util.Lists;

import java.util.List;
import java.util.Objects;
import org.example.constant.CardRarity;

@Getter
@Setter
@CardInfo(
    name = "计拍侏儒",
    job = "中立",
    race = {"机械"},
    rarity = CardRarity.BRONZE,
    cost = 3,
    atk = 2,
    hp = 4,
    mark = """
        每当打出一张费用为（X）的卡牌，抽一张费用为（X+1）的卡牌，然后调高
        """,
    subMark = "X等于{}"
)
public class jpzr extends FollowCard {

    public String getSubMark() {
        return subMark.replaceAll("\\{}",getCount()+"");
    }

    public void init() {
        setMaxHp(getHp());
        count();
        addEffects((new Effect(this,this, EffectTiming.WhenPlay,
            o->{
                Card card = (Card) o;
                return Objects.equals(card.getCost(), getCount());
            },
            obj->{
                ownerPlayer().draw(card -> Objects.equals(card.getCost(), getCount()));
                count();
            })));
    }

}
