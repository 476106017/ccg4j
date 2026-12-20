package org.example.card.ccg.fairy.amulet;

import lombok.Getter;
import lombok.Setter;
import org.example.card.CardInfo;
import org.example.card.AmuletCard;
import org.example.card.Card;
import org.example.card._derivant.Derivant;
import org.example.constant.EffectTiming;
import org.example.game.Effect;
import org.example.system.util.Lists;

import java.util.ArrayList;
import java.util.List;
import org.example.constant.CardRarity;

@Getter
@Setter
@CardInfo(
    name = "森林之核",
    job = "妖精",
    race = {"机械"},
    rarity = CardRarity.SILVER,
    cost = 3,
    mark = """
        我方召唤时：除外此卡，增加2张妖精萤火到手牌中。
        """
)
public class ArborealCore extends AmuletCard {

    public void init() {
        addEffects((new Effect(this,this, EffectTiming.WhenSummon, obj->{
            getInfo().exile(this);

            List<Card> addCards = new ArrayList<>();
            addCards.add(createCard(Derivant.FairyWisp.class));
            addCards.add(createCard(Derivant.FairyWisp.class));
            ownerPlayer().addHand(addCards);
        })));
    }

}
