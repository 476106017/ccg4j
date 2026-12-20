package org.example.card.ccg.festival.follow;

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
    name = "音乐节保安",
    job = "中立",
    rarity = CardRarity.BRONZE,
    cost = 3,
    atk = 2,
    hp = 5,
    mark = """
        压轴：使所有敌方随从攻击本随从
        """
)
public class yyjba extends FollowCard {

    public void init() {
        setMaxHp(getHp());
        getKeywords().add("守护");
        setPlay(new Play(()->{
            if(ownerPlayer().getPpNum()==0) {
                List<FollowCard> follows = enemyPlayer().getAreaFollowsAsFollow();
                follows.forEach(followCard -> {
                    if(atArea()) followCard.attack(this);
                });
            }
        }));
    }

}
