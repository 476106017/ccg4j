package org.example.card.lol.follow;

import lombok.Getter;
import lombok.Setter;
import org.example.card.CardInfo;
import org.example.card.FollowCard;
import org.example.constant.EffectTiming;
import org.example.game.Damage;
import org.example.game.Effect;
import org.example.system.util.Lists;

import java.util.List;
import org.example.constant.CardRarity;

@Getter
@Setter
@CardInfo(
    name = "寒冰射手艾希",
    job = "英雄联盟",
    rarity = CardRarity.SILVER,
    cost = 4,
    atk = 3,
    hp = 5,
    mark = """
    攻击时：如果攻击随从，使目标获得一层【冻结】
    """
)
public class Ashe extends FollowCard {

    public void init() {
        setMaxHp(getHp());
        getKeywords().add("远程");
        addEffects(new Effect(this,this, EffectTiming.WhenAttack, obj->{
            Damage damage = (Damage) obj;
            if(damage.getTo() instanceof FollowCard toFollow){
                toFollow.addKeyword("冻结");
            }
        }));
    }
}
