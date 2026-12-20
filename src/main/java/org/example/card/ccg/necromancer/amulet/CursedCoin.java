package org.example.card.ccg.necromancer.amulet;

import lombok.Getter;
import lombok.Setter;
import org.example.card.CardInfo;
import org.example.card.AmuletCard;
import org.example.constant.EffectTiming;
import org.example.game.Effect;
import org.example.system.util.Lists;

import java.util.List;
import org.example.constant.CardRarity;

@Getter
@Setter
@CardInfo(
    name = "诅咒的硬币",
    job = "死灵术士",
    rarity = CardRarity.BRONZE,
    cost = 1,
    mark = """
        回合结束时：死灵术 2：抽1张牌
        """
)
public class CursedCoin extends AmuletCard {

    public void init() {
        setCountDown(3);
        addEffects((new Effect(this,this, EffectTiming.EndTurn,
            ()->  ownerPlayer().costGraveyardCountTo(2,()-> ownerPlayer().draw(1)))));
    }

}
