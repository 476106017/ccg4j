package org.example.card.ccg.hunter.follow;

import lombok.Getter;
import lombok.Setter;
import org.example.card.CardInfo;
import org.example.card.FollowCard;
import org.example.card.ccg.hunter.Rexxar;
import org.example.game.Play;
import org.example.system.util.Lists;

import java.util.List;
import org.example.constant.CardRarity;

@Getter
@Setter
@CardInfo(
    name = "艾拉隆",
    job = "猎人",
    rarity = CardRarity.BRONZE,
    cost = 5,
    atk = 4,
    hp = 5,
    mark = """
        战吼：召唤每种灵种各1个
        """
)
public class Aralon extends FollowCard {

    public void init() {
        setMaxHp(getHp());
        setPlay(new Play(()-> {
            ownerPlayer().summon(createCard(Rexxar.FoxSpiritWildseed.class));
            ownerPlayer().summon(createCard(Rexxar.BearSpiritWildseed.class));
            ownerPlayer().summon(createCard(Rexxar.StagSpiritWildseed.class));
        }));
    }

}
