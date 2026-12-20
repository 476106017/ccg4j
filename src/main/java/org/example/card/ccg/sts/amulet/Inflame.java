package org.example.card.ccg.sts.amulet;

import lombok.Getter;
import lombok.Setter;
import org.example.card.CardInfo;
import org.example.card.AmuletCard;
import org.example.game.Play;
import org.example.system.util.Lists;

import java.util.List;

import static org.example.constant.CounterKey.STRENGTH;
import org.example.constant.CardRarity;

@Getter
@Setter
@CardInfo(
    name = "燃烧",
    job = "杀戮尖塔",
    rarity = CardRarity.BRONZE,
    cost = 2,
    mark = """
        战吼：获得2(3)点力量
        """
)
public class Inflame extends AmuletCard {

    public void init() {
        setPlay(new Play(()-> {
            ownerPlayer().count(STRENGTH,isUpgrade()?3:2);
        }));
    }
}
