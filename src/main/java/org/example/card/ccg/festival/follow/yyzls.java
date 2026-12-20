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
    name = "音乐治疗师",
    job = "中立",
    rarity = CardRarity.BRONZE,
    cost = 2,
    atk = 2,
    hp = 3,
    mark = """
        战吼：压轴：获得【吸血】
        """
)
public class yyzls extends FollowCard {

    public void init() {
        setMaxHp(getHp());
        getKeywords().add("突进");

        setPlay(new Play(()->{
            if(ownerPlayer().getPpNum()==0)
                addKeyword("吸血");
        }));
    }

}
