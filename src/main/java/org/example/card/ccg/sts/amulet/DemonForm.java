package org.example.card.ccg.sts.amulet;

import lombok.Getter;
import lombok.Setter;
import org.example.card.CardInfo;
import org.example.card.AmuletCard;
import org.example.constant.EffectTiming;
import org.example.game.Effect;
import org.example.game.Play;
import org.example.system.util.Lists;

import java.util.List;

import static org.example.constant.CounterKey.STRENGTH;
import org.example.constant.CardRarity;

@Getter
@Setter
@CardInfo(
    name = "恶魔形态",
    job = "杀戮尖塔",
    rarity = CardRarity.BRONZE,
    cost = 4,
    mark = """
        回合开始时：获得2(3)点力量
        """
)
public class DemonForm extends AmuletCard {

    public void init() {
        addEffects(new Effect(this,this, EffectTiming.BeginTurn,
            ()->ownerPlayer().count(STRENGTH,isUpgrade()?3:2)));
    }
}
