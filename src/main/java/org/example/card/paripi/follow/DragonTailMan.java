package org.example.card.paripi.follow;

import lombok.Getter;
import lombok.Setter;
import org.example.card.CardInfo;
import org.example.card.FollowCard;
import org.example.card.paripi.Kongming;
import org.example.game.Play;
import org.example.system.util.Lists;

import java.util.List;
import org.example.constant.CardRarity;

@Getter
@Setter
@CardInfo(
    name = "难以接近的龙尾人",
    job = "派对咖",
    rarity = CardRarity.SILVER,
    cost = 2,
    atk = 3,
    hp = 3,
    mark = """
        战吼：破坏自己全部随从，派对热度+X（X是破坏随从的数量）
        """
)
public class DragonTailMan extends FollowCard {

    public void init() {
        setMaxHp(getHp());
        setPlay(new Play(()->{
            int destroy = destroy(ownerPlayer().getAreaFollowsBy(p->p!=this));
            if(ownerLeader() instanceof Kongming kongming){
                kongming.addPartyHot(destroy);
            }

        }));

    }
}
