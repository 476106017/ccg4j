package org.example.card.ccg.hunter.follow;

import lombok.Getter;
import lombok.Setter;
import org.example.card.CardInfo;
import org.example.card.Card;
import org.example.card.FollowCard;
import org.example.game.Play;
import org.example.system.util.Lists;

import java.util.List;
import org.example.constant.CardRarity;

@Getter
@Setter
@CardInfo(
    name = "K9-0型机械狗",
    job = "猎人",
    race = {"机械"},
    rarity = CardRarity.BRONZE,
    cost = 2,
    atk = 2,
    hp = 3,
    mark = """
        战吼：如果底牌是费用为1的随从，则召唤它
        """
)
public class K90tron extends FollowCard {

    public void init() {
        setMaxHp(getHp());
        setPlay(new Play(()->{
            List<Card> deck = ownerPlayer().getDeck();
            if(!deck.isEmpty()){
                Card card = deck.get(deck.size() - 1);
                if(card instanceof FollowCard followCard && card.getCost()==1){
                    followCard.removeWhenNotAtArea();
                    ownerPlayer().summon(followCard);
                }else {
                    info.msg(getNameWithOwner() + "没有召唤出任何随从！");
                }
            }
        }));
    }

}
