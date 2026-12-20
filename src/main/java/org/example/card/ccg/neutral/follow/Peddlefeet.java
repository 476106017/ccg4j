package org.example.card.ccg.neutral.follow;

import lombok.Getter;
import lombok.Setter;
import org.example.card.CardInfo;
import org.example.card.FollowCard;
import org.example.constant.EffectTiming;
import org.example.game.Effect;
import org.example.system.util.Lists;

import java.util.List;
import org.example.constant.CardRarity;

@Getter
@Setter
@CardInfo(
    name = "匹德菲特",
    job = "中立",
    rarity = CardRarity.GOLD,
    cost = 4,
    atk = 3,
    hp = 3,
    mark = """
        我方出牌时：如果使用的是随从，则搜索全部同名牌
        """
)
public class Peddlefeet extends FollowCard {

    public void init() {
        setMaxHp(getHp());
        addEffects((new Effect(this,this, EffectTiming.WhenPlay,
            obj-> obj instanceof FollowCard,
            obj->{
                FollowCard follow = (FollowCard)obj;
                ownerPlayer().draw(
                    card -> card.getName().equals(follow.getName()),
                    ownerPlayer().getDeckMax());
            })));
    }
}
