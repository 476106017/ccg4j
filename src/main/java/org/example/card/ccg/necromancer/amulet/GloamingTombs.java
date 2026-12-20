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
    name = "林立的墓地",
    job = "死灵术士",
    rarity = CardRarity.BRONZE,
    cost = 2,
    mark = """
        我方召唤时：墓地+1
        """
)
public class GloamingTombs extends AmuletCard {

    public void init() {
        addEffects((new Effect(this,this,
            EffectTiming.WhenSummon, obj -> ownerPlayer().countToGraveyard(1))));
    }

}
