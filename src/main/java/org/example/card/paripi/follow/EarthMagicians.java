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
    name = "疯狂的土系魔法师",
    job = "派对咖",
    rarity = CardRarity.SILVER,
    cost = 2,
    atk = 2,
    hp = 2,
    mark = """
        战吼：对所有随从造成1点伤害。派对热度 3：重复1次。
        """
)
public class EarthMagicians extends FollowCard {

    public void init() {
        setMaxHp(getHp());
        setPlay(new Play(()->{
            info.damageMulti(this,info.getAreaFollowsAsGameObj(),1);
            if(ownerLeader() instanceof Kongming kongming){
                kongming.costPartyHotTo(3,()->
                    info.damageMulti(this,info.getAreaFollowsAsGameObj(),1));
            }
        }));

    }
}
