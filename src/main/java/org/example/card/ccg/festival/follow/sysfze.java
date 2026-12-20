package org.example.card.ccg.festival.follow;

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
    name = "摄影师菲兹尔",
    job = "中立",
    rarity = CardRarity.BRONZE,
    cost = 3,
    atk = 3,
    hp = 3,
    mark = """
        战吼：拍摄你的手牌，并将照片洗入牌库
        压轴：然后自拍一张！
        """
)
public class sysfze extends FollowCard {

    private FollowCard targetFollow;

    public void init() {
        setMaxHp(getHp());

        setPlay(new Play(()->{
            List<Card> copy = new ArrayList<>();
            ownerPlayer().getHand().forEach(card -> copy.add(card.copy()));
            ownerPlayer().addDeck(copy);
            if(ownerPlayer().getPpNum()==0){
                ownerPlayer().addDeck(copyBy(ownerPlayer()));
            }
        }));
    }

}
