package org.example.card.ccg.hunter.follow;

import lombok.Getter;
import lombok.Setter;
import org.example.card.CardInfo;
import org.example.card.FollowCard;
import org.example.game.Play;
import org.example.system.util.Lists;

import java.util.List;
import org.example.constant.CardRarity;

@Getter
@Setter
@CardInfo(
    name = "宠物收集者",
    job = "猎人",
    rarity = CardRarity.BRONZE,
    cost = 5,
    atk = 4,
    hp = 4,
    mark = """
        战吼：招募1只费用5以下的野兽
        """
)
public class PetCollector extends FollowCard {

    public void init() {
        setMaxHp(getHp());
        setPlay(new Play(()-> {
            ownerPlayer().hire(card -> card instanceof FollowCard && card.hasRace("野兽") && card.getCost()<=5);
        }));
    }

}
