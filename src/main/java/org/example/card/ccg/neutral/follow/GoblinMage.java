package org.example.card.ccg.neutral.follow;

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
    name = "迷你哥布林法师",
    job = "中立",
    race = {"人类"},
    rarity = CardRarity.BRONZE,
    cost = 3,
    atk = 2,
    hp = 2,
    mark = """
        战吼：搜索1张费用为2的随从
        """
)
public class GoblinMage extends FollowCard {

    public void init() {
        setMaxHp(getHp());
        setPlay(new Play(()->
            ownerPlayer().draw(card -> card.getCost().equals(2))));
    }
}
