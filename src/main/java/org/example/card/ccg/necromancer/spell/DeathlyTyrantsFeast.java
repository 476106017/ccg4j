package org.example.card.ccg.necromancer.spell;

import lombok.Getter;
import lombok.Setter;
import org.example.card.CardInfo;
import org.example.card.FollowCard;
import org.example.card.SpellCard;
import org.example.game.Play;
import org.example.system.util.Lists;

import java.util.List;
import org.example.constant.CardRarity;

@Getter
@Setter
@CardInfo(
    name = "死之龙的暴食",
    job = "死灵术士",
    rarity = CardRarity.BRONZE,
    cost = 4,
    mark = """
        使1个己方随从+3/+3
        死灵术 20：效果变为+10/+10
        """
)
public class DeathlyTyrantsFeast extends SpellCard {

    public void init() {
        setPlay(new Play(()->ownerPlayer().getAreaFollowsAsGameObj(),
            true,
            obj->{
                if(!ownerPlayer().costGraveyardCountTo(20,
                    ()->((FollowCard)obj).addStatus(10,10))){
                    ((FollowCard)obj).addStatus(3,3);
                }
            }));
    }

}
