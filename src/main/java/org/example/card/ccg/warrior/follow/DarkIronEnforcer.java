package org.example.card.ccg.warrior.follow;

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
    name = "黑铁执行者",
    job = "战士",
    rarity = CardRarity.BRONZE,
    cost = 6,
    atk = 6,
    hp = 6,
    mark = """
        受伤时：随机对1个敌方随从造成等量伤害
        """
)
public class DarkIronEnforcer extends FollowCard {

    public void init() {
        setMaxHp(getHp());

        addEffects(new Effect(this,this, EffectTiming.AfterDamaged,obj->{
            Damage damage = (Damage) obj;
            info.damageEffect(this,Lists.randOf(enemyPlayer().getAreaFollowsAsFollow()), damage.getDamage());
        }));
    }
}
