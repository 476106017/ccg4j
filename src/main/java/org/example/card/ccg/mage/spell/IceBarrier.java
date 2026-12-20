package org.example.card.ccg.mage.spell;

import lombok.Getter;
import lombok.Setter;
import org.example.card.CardInfo;
import org.example.card.SpellCard;
import org.example.game.Play;
import org.example.system.util.Lists;

import java.util.List;

import static org.example.constant.CounterKey.BLOCK;
import org.example.constant.CardRarity;

@Getter
@Setter
@CardInfo(
    name = "寒冰护体",
    job = "法师",
    race = {"冰霜"},
    rarity = CardRarity.BRONZE,
    cost = 3,
    mark = """
        获得8层格挡
        """
)
public class IceBarrier extends SpellCard {

    public void init() {
        getKeywords().add("速攻");
        setPlay(new Play(()->{
            ownerPlayer().count(BLOCK,8);
        }));
    }
}
