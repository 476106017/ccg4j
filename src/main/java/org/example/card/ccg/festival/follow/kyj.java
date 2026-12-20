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
    name = "扩音机",
    job = "中立",
    race = {"机械"},
    rarity = CardRarity.BRONZE,
    cost = 2,
    atk = 2,
    hp = 3,
    mark = """
        战吼：将你的法力值上限和手牌上限变为11
        """
)
public class kyj extends FollowCard {

    public void init() {
        setMaxHp(getHp());

        setPlay(new Play(()->{
            ownerPlayer().setPpLimit(11);
            if(ownerPlayer().getPpMax()>11)
                ownerPlayer().setPpMax(11);

            ownerPlayer().setHandMax(11);
        }));
    }

}
