package org.example.card.ccg.rogue.spell;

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
    name = "幻觉",
    job = "潜行者",
    rarity = CardRarity.BRONZE,
    cost = 1,
    mark = """
        发现1张牌
        """
)
public class Hallucination extends SpellCard {

    public void init() {
        setPlay(new Play(()->ownerPlayer().discoverCard(card -> true,
            card ->  ownerPlayer().addHand(card.copyBy(ownerPlayer())))));
    }
}
