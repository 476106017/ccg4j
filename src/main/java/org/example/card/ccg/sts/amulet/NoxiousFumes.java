package org.example.card.ccg.sts.amulet;

import lombok.Getter;
import lombok.Setter;
import org.example.card.CardInfo;
import org.example.card.AmuletCard;
import org.example.constant.EffectTiming;
import org.example.game.Effect;
import org.example.system.util.Lists;

import java.util.List;

import static org.example.constant.CounterKey.POISON;
import static org.example.constant.CounterKey.STRENGTH;
import org.example.constant.CardRarity;

@Getter
@Setter
@CardInfo(
    name = "毒雾",
    job = "杀戮尖塔",
    rarity = CardRarity.BRONZE,
    cost = 2,
    mark = """
        回合开始时：给予对手2（3）层中毒。
        """
)
public class NoxiousFumes extends AmuletCard {

    public void init() {
        addEffects(new Effect(this,this, EffectTiming.BeginTurn,
            ()->{
                final int n = isUpgrade()?3:2;
                enemyPlayer().count(POISON,n);
            }));
    }
}
