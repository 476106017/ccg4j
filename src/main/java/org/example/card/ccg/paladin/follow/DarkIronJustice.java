package org.example.card.ccg.paladin.follow;

import lombok.Getter;
import lombok.Setter;
import org.example.card.CardInfo;
import org.example.card.AreaCard;
import org.example.card.FollowCard;
import org.example.constant.EffectTiming;
import org.example.game.Effect;
import org.example.system.util.Lists;

import java.util.List;
import org.example.constant.CardRarity;

@Getter
@Setter
@CardInfo(
    name = "黑铁裁决者",
    job = "圣骑士",
    rarity = CardRarity.BRONZE,
    cost = 5,
    atk = 3,
    hp = 5,
    mark = """
        敌方召唤时：如果召唤的是生命值5以上的随从，则将其生命值降为1
        """
)
public class DarkIronJustice extends FollowCard {

    public void init() {
        setMaxHp(getHp());
        addEffects(new Effect(this,this, EffectTiming.WhenEnemySummon,
            obj-> {
                List<AreaCard> areaCards = (List<AreaCard>) obj;
                return areaCards.stream()
                    .anyMatch(areaCard -> areaCard instanceof FollowCard followCard && followCard.getHp()>=5);
            },
            obj->{
                List<AreaCard> areaCards = (List<AreaCard>) obj;
                areaCards.stream()
                    .filter(areaCard -> areaCard instanceof FollowCard followCard && followCard.getHp()>=5)
                    .forEach(areaCard -> ((FollowCard)areaCard).setHp(1));
        }));
    }
}
