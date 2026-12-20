package org.example.card.paripi.amulet;

import lombok.Getter;
import lombok.Setter;
import org.example.card.CardInfo;
import org.example.card.AmuletCard;
import org.example.constant.EffectTiming;
import org.example.game.Damage;
import org.example.game.Effect;
import org.example.system.util.Lists;

import java.util.List;
import org.example.constant.CardRarity;

@Getter
@Setter
@CardInfo(
    name = "石兵八阵",
    job = "派对咖",
    race = {"阵法"},
    rarity = CardRarity.GOLD,
    cost = 8,
    mark = """
        双方随从攻击时，己方场上每有1个随从便降低15%命中率
        """
)
public class Sekiheihatijin extends AmuletCard {

    public void init() {

        addEffects((new Effect(this,this, EffectTiming.WhenOtherAttack, obj->{
            Damage damage = (Damage) obj;
            int size = damage.getFrom().ownerPlayer().getAreaFollows().size();

            if(Math.random()> 0.15*size)return;
            getInfo().msg("丢失！");
            damage.setMiss(true);
        }
        )));
    }

}
