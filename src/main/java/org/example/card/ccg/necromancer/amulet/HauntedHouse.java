package org.example.card.ccg.necromancer.amulet;

import lombok.Getter;
import lombok.Setter;
import org.example.card.CardInfo;
import org.example.card.AmuletCard;
import org.example.card._derivant.Derivant;
import org.example.constant.EffectTiming;
import org.example.game.Effect;
import org.example.system.util.Lists;

import java.util.List;
import org.example.constant.CardRarity;

@Getter
@Setter
@CardInfo(
    name = "幽灵宅邸",
    job = "死灵术士",
    rarity = CardRarity.BRONZE,
    cost = 1,
    mark = """
        发动死灵术时：召唤1个怨灵
        """
)
public class HauntedHouse extends AmuletCard {

    public void init() {
        setCountDown(3);
        addEffects((new Effect(this,this,
            EffectTiming.WhenCostGraveyard, obj -> ownerPlayer().summon(createCard(Derivant.Ghost.class)))));
    }

}
