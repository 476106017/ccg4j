package org.example.card.ccg.paladin.follow;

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
    name = "怂骑士",
    job = "圣骑士",
    race = {"人类"},
    rarity = CardRarity.BRONZE,
    cost = 1,
    atk = 0,
    hp = 5,
    mark = """
        受伤时：如果没有死亡，则返回手牌
        """
)
public class CowardlyKnight extends FollowCard {

    public void init() {
        setMaxHp(getHp());
        getKeywords().add("守护");
        addEffects(new Effect(this,this, EffectTiming.AfterDamaged,obj->{
            if(atArea() && getHp()>0){
                backToHand();
            }
        }));
    }
}
