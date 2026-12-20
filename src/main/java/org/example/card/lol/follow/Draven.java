package org.example.card.lol.follow;

import lombok.Getter;
import lombok.Setter;
import org.example.card.CardInfo;
import org.example.card.FollowCard;
import org.example.constant.EffectTiming;
import org.example.game.Damage;
import org.example.game.Effect;
import org.example.game.Play;
import org.example.system.util.Lists;

import java.util.List;
import org.example.constant.CardRarity;

@Getter
@Setter
@CardInfo(
    name = "德莱文",
    job = "英雄联盟",
    rarity = CardRarity.SILVER,
    cost = 5,
    atk = 6,
    hp = 4,
    mark = """
    攻击时：如果在己方战场上的位置与召唤时相同，则造成额外2点伤害
    """
)
public class Draven extends FollowCard {

    private int summonPosition;

    public void init() {
        setMaxHp(getHp());
        getKeywords().add("自愈");
        setPlay(new Play(()->{
            summonPosition = ownerPlayer().getArea().indexOf(this);
        }));
        addEffects(new Effect(this,this, EffectTiming.WhenAttack, obj->{
            int position = ownerPlayer().getArea().indexOf(this);
            if(summonPosition == position){
                Damage damage = (Damage) obj;
                damage.addDamage(2);
            }
        }));
    }

}
