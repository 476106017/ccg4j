package org.example.card.passive;

import lombok.Getter;
import lombok.Setter;
import org.example.card.CardInfo;
import org.example.card.Card;
import org.example.card.FollowCard;
import org.example.card.SpellCard;
import org.example.game.Play;
import org.example.system.util.Lists;

import java.util.List;
import org.example.constant.CardRarity;

@Getter
@Setter
@CardInfo(
    name = "小型背包",
    job = "被动",
    rarity = CardRarity.BRONZE,
    cost = 3,
    mark = """
        抽2张牌
        """
)
public class SmallBackpacks extends SpellCard {

    public void init() {
        setPlay(new Play(()->{
            ownerPlayer().draw(2);
        }));
    }

}
