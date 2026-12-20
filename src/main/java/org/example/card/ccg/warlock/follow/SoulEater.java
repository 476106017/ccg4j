package org.example.card.ccg.warlock.follow;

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
    name = "吞灵者",
    job = "术士",
    rarity = CardRarity.BRONZE,
    cost = 5,
    atk = 5,
    hp = 5,
    mark = """
        玩家在召唤时受到疲劳伤害
        """
)
public class SoulEater extends FollowCard {

    public void init() {
        setMaxHp(getHp());
        addEffects((new Effect(this,this,
            EffectTiming.WhenSummon, areaCard -> ownerPlayer().wearyDamaged())));
        addEffects((new Effect(this,this,
            EffectTiming.WhenEnemySummon,areaCard -> enemyPlayer().wearyDamaged())));

    }
}
