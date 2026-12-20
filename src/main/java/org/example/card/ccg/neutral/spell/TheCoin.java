package org.example.card.ccg.neutral.spell;

import lombok.Getter;
import lombok.Setter;
import org.example.card.CardInfo;
import org.example.card.SpellCard;
import org.example.game.GameObj;
import org.example.game.Play;
import org.example.system.util.Lists;

import java.util.ArrayList;
import java.util.List;
import org.example.constant.CardRarity;

@Getter
@Setter
@CardInfo(
    name = "幸运币",
    job = "中立",
    rarity = CardRarity.SILVER,
    cost = 0,
    mark = """
        在本回合中，获得一个法力水晶。
        """
)
public class TheCoin extends SpellCard {

    public void init() {
        setPlay(new Play(()->{
            ownerPlayer().addPp(1);
        }));
    }

}
