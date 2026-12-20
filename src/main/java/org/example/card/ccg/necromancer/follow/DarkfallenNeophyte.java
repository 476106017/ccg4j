package org.example.card.ccg.necromancer.follow;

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
    name = "黑暗堕落者新兵",
    job = "死灵术士",
    rarity = CardRarity.BRONZE,
    cost = 3,
    atk = 2,
    hp = 5,
    mark = """
        死灵术 2：使手牌中的随从获得+2/+0
        """
)
public class DarkfallenNeophyte extends FollowCard {

    public void init() {
        setMaxHp(getHp());
        setPlay(new Play(()->{
            ownerPlayer().costGraveyardCountTo(2,()->
                ownerPlayer().getHandFollows().forEach(followCard ->
                    followCard.addStatus(2,0)));
        }));
    }
}
