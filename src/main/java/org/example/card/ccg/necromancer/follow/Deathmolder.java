package org.example.card.ccg.necromancer.follow;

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
    name = "铸亡者",
    job = "死灵术士",
    race = {"恶魔"},
    rarity = CardRarity.BRONZE,
    cost = 6,
    atk = 5,
    hp = 8,
    mark = """
        主战者受到疲劳伤害后，发动亡灵召还：X（X是本次伤害值）
        """
)
public class Deathmolder extends FollowCard {

    public void init() {
        setMaxHp(getHp());
        addEffects((new Effect(this,this,
            EffectTiming.AfterLeaderDamaged, obj -> {
            Damage damage = (Damage) obj;
            ownerPlayer().recall(damage.getDamage());
        })));
    }
}
