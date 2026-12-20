package org.example.card.paripi.follow;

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
    name = "明星侍从",
    job = "派对咖",
    rarity = CardRarity.SILVER,
    cost = 4,
    atk = 1,
    hp = 1,
    mark = """
        战吼：抽2张牌，如果抽到战吼随从，则召唤到场上并且触发战吼效果
        """
)
public class PartyServant extends FollowCard {

    public void init() {
        setMaxHp(getHp());
        setPlay(new Play(()->{
            List<Card> draw = ownerPlayer().draw(2);
            draw.forEach(card ->{
                if(card instanceof FollowCard followCard && followCard.getPlay()!=null){
                    ownerPlayer().summon(followCard);
                    followCard.fanfare();
                }
            });

        }));

    }
}
