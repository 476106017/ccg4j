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
import org.example.constant.CardRarity;

@Getter
@Setter
@CardInfo(
    name = "涂毒",
    job = "杀戮尖塔",
    rarity = CardRarity.BRONZE,
    cost = 3,
    mark = """
        每有一次攻击对主战者造成未被格挡的伤害，就给予1层中毒。
        """
)
public class Envenom extends AmuletCard {

    public void init() {
        addEffects(new Effect(this,this, EffectTiming.BeginTurn,
            ()->{
                final int n = isUpgrade()?3:2;
                enemyPlayer().count(POISON,n);
            }));
    }
}
