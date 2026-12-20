package org.example.card.ccg.shaman.spell;

import lombok.Getter;
import lombok.Setter;
import org.example.card.CardInfo;
import org.example.card.SpellCard;
import org.example.game.Play;
import org.example.system.util.Lists;

import java.util.List;
import org.example.constant.CardRarity;

@Getter
@Setter
@CardInfo(
    name = "小小挫折",
    job = "萨满",
    rarity = CardRarity.BRONZE,
    cost = 2,
    mark = """
        双方PP最大值-1
        """
)
public class AMinorSetback extends SpellCard {

    public void init() {
        setPlay(new Play(()->{
                ownerPlayer().setPpMax(ownerPlayer().getPpMax() - 1);
                enemyPlayer().setPpMax(enemyPlayer().getPpMax() - 1);
            }
        ));
    }

}
