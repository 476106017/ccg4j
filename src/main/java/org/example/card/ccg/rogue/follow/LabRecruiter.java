package org.example.card.ccg.rogue.follow;

import lombok.Getter;
import lombok.Setter;
import org.example.card.CardInfo;
import org.example.card.Card;
import org.example.card.FollowCard;
import org.example.game.Play;
import org.example.system.util.Lists;

import java.util.ArrayList;
import java.util.List;
import org.example.constant.CardRarity;

@Getter
@Setter
@CardInfo(
    name = "实验室招募员",
    job = "潜行者",
    rarity = CardRarity.BRONZE,
    cost = 2,
    atk = 2,
    hp = 2,
    mark = """
        战吼：将1名我方随从的3张复制洗入牌堆
        """
)
public class LabRecruiter extends FollowCard {

    public void init() {
        setMaxHp(getHp());
        setPlay(new Play(
            ()->ownerPlayer().getAreaFollowsAsGameObj(),true,
            gameObjs -> {
                FollowCard followCard = (FollowCard) gameObjs;
                List<Card> addCards = new ArrayList<>();

                addCards.add(followCard.copy());
                addCards.add(followCard.copy());
                addCards.add(followCard.copy());

                ownerPlayer().addDeck(addCards);
            }));
    }
}
