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
import org.example.constant.CardRarity;

@Getter
@Setter
@CardInfo(
    name = "摇滚巨石",
    job = "中立",
    race = {"元素"},
    rarity = CardRarity.BRONZE,
    cost = 2,
    atk = 2,
    hp = 2,
    mark = """
        增幅：费用为1的牌，使本随从获得+1/+1
        """
)
public class ygjs extends FollowCard {

    private FollowCard targetFollow;

    public void init() {
        setMaxHp(getHp());
        getKeywords().add("突进");

        addEffects((new Effect(this,this, EffectTiming.Boost,
            card-> ((Card)card).getCost()==1,
            card-> addStatus(1,1)
        )));
    }

}
