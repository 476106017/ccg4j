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
    name = "灵体偷猎者",
    job = "猎人",
    rarity = CardRarity.BRONZE,
    cost = 2,
    atk = 2,
    hp = 2,
    mark = """
        战吼：随机召唤1个灵种
        """
)
public class SpiritPoacher extends FollowCard {

    public void init() {
        setMaxHp(getHp());
        setPlay(new Play(()->{
            switch ((int)(Math.random()*3)){
                case 0 -> ownerPlayer().summon(createCard(Rexxar.FoxSpiritWildseed.class));
                case 1 -> ownerPlayer().summon(createCard(Rexxar.BearSpiritWildseed.class));
                case 2 -> ownerPlayer().summon(createCard(Rexxar.StagSpiritWildseed.class));
            }
        }));
    }

}
