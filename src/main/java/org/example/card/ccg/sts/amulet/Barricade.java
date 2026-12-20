package org.example.card.ccg.sts.amulet;

import lombok.Getter;
import lombok.Setter;
import org.example.card.CardInfo;
import org.example.card.AmuletCard;
import org.example.game.Play;
import org.example.system.util.Lists;

import java.util.List;
import org.example.constant.CardRarity;

@Getter
@Setter
@CardInfo(
    name = "壁垒",
    job = "杀戮尖塔",
    rarity = CardRarity.BRONZE,
    cost = 4,
    mark = """
        战吼：格挡不再在你的回合开始时消失。(回馈1pp)
        """
)
public class Barricade extends AmuletCard {

    public void init() {
        setPlay(new Play(()-> {
            ownerPlayer().count("壁垒");
            if(isUpgrade())ownerPlayer().addPp(1);
        }));
    }
}
