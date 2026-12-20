package org.example.card.lol.follow;

import lombok.Getter;
import lombok.Setter;
import org.example.card.CardInfo;
import org.example.card.FollowCard;
import org.example.constant.EffectTiming;
import org.example.game.Damage;
import org.example.game.Effect;
import org.example.game.GameObj;
import org.example.game.Leader;
import org.example.system.util.Lists;

import java.util.List;

import static org.example.constant.CounterKey.POISON;
import org.example.constant.CardRarity;

@Getter
@Setter
@CardInfo(
    name = "瘟疫之源",
    job = "英雄联盟",
    rarity = CardRarity.SILVER,
    cost = 3,
    atk = 1,
    hp = 1,
    mark = """
        攻击时：给予目标2层【中毒】
        """
)
public class ThePlagueRat extends FollowCard {

    private boolean turnDamaged = false;

    public void init() {
        setMaxHp(getHp());
        getKeywords().add("远程");
        getKeywords().add("疾驰");
        addEffects(new Effect(this,this, EffectTiming.WhenAttack, obj->{
            Damage damage = (Damage) obj;
            final GameObj to = damage.getTo();
            if(to instanceof FollowCard toFollow){
                toFollow.addKeywordN("中毒",2);
            }else if(to instanceof Leader leader){
                leader.ownerPlayer().count(POISON,2);
            }
        }));
    }
}
