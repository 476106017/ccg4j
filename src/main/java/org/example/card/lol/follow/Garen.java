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
    name = "盖伦",
    job = "英雄联盟",
    rarity = CardRarity.SILVER,
    cost = 5,
    atk = 3,
    hp = 9,
    mark = """
        攻击时：如果攻击随从，则造成与目标缺失生命值等量的伤害
        回合结束时：如果在本回合未受伤，则回复5点生命值
        """
)
public class Garen extends FollowCard {

    private boolean turnDamaged = false;

    public void init() {
        setMaxHp(getHp());
        addEffects(new Effect(this,this, EffectTiming.WhenAttack, obj->{
            Damage damage = (Damage) obj;
            if(damage.getTo() instanceof FollowCard toFollow){
                info.damageEffect(this,toFollow,toFollow.getMaxHp()-toFollow.getHp());
            }
        }));
        addEffects(new Effect(this, this, EffectTiming.AfterDamaged,o -> {
            setTurnDamaged(true);
        }));
        addEffects(new Effect(this, this, EffectTiming.EndTurn,() -> {
            if (!isTurnDamaged())
                this.heal(5);
            setTurnDamaged(false);
        }));
    }
}
