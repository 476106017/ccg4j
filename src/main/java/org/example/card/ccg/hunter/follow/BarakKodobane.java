package org.example.card.ccg.hunter.follow;

import lombok.Getter;
import lombok.Setter;
import org.example.card.CardInfo;
import org.example.card.FollowCard;
import org.example.card.SpellCard;
import org.example.game.Play;
import org.example.system.util.Lists;

import java.util.List;
import org.example.constant.CardRarity;

@Getter
@Setter
@CardInfo(
    name = "巴拉克·科多班恩",
    job = "猎人",
    rarity = CardRarity.BRONZE,
    cost = 5,
    atk = 3,
    hp = 5,
    mark = """
        战吼：搜索费用为1/2/3的法术牌各一张
        """
)
public class BarakKodobane extends FollowCard {

    public void init() {
        setMaxHp(getHp());
        setPlay(new Play(()-> {
            ownerPlayer().draw(card -> card instanceof SpellCard && card.getCost().equals(1));
            ownerPlayer().draw(card -> card instanceof SpellCard && card.getCost().equals(2));
            ownerPlayer().draw(card -> card instanceof SpellCard && card.getCost().equals(3));
        }));
    }

}
