package org.example.card.ccg.festival.spell;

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
    name = "黑石摇滚",
    job = "战士",
    race = {"火焰"},
    rarity = CardRarity.BRONZE,
    cost = 5,
    mark = """
        使牌库中所有随从获得+X/+X（X是它的费用）
        """
)
public class hsyg extends SpellCard {

    public void init() {
        setPlay(new Play(
            () -> {
                ownerPlayer().getDeck().forEach(card -> {
                    if(card instanceof FollowCard followCard){
                        followCard.addStatus(followCard.getCost(),followCard.getCost());
                    }
                });
            }));
    }

}
