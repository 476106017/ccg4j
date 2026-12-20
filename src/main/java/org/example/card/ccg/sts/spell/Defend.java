package org.example.card.ccg.sts.spell;

import lombok.Getter;
import lombok.Setter;
import org.example.card.CardInfo;
import org.example.card.SpellCard;
import org.example.game.GameObj;
import org.example.game.Play;
import org.example.system.util.Lists;

import java.util.ArrayList;
import java.util.List;

import static org.example.constant.CounterKey.BLOCK;
import org.example.constant.CardRarity;

@Getter
@Setter
@CardInfo(
    name = "防御",
    job = "杀戮尖塔",
    rarity = CardRarity.BRONZE,
    cost = 2,
    mark = """
        获得5(8)点格挡。
        """
)
public class Defend extends SpellCard {

    public void init() {
        setPlay(new Play(()->{
            ownerPlayer().count(BLOCK,isUpgrade()?8:5);
        }));
    }

}
