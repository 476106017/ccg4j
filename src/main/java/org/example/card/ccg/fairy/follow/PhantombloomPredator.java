package org.example.card.ccg.fairy.follow;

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
    name = "妖花捕食者",
    job = "妖精",
    rarity = CardRarity.SILVER,
    cost = 2,
    atk = 2,
    hp = 2,
    mark = """
        战吼：返回1张费用为1的随从，获得+1/+0、疾驰
        """
)
public class PhantombloomPredator extends FollowCard {

    public void init() {
        setMaxHp(getHp());
        setPlay(new Play(
            ()->ownerPlayer().getAreaFollowsAsGameObjBy(followCard -> followCard.getCost()==1),
            false,
            target->{
                if(target!=null){
                    FollowCard followCard = (FollowCard) target;
                    followCard.backToHand();
                    addStatus(1,0);
                    addKeyword("疾驰");
                }
            }));
    }
}
