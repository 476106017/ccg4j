package org.example.card.ccg.warlock.follow;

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
    name = "高阶祭司基尔娜拉",
    job = "术士",
    rarity = CardRarity.BRONZE,
    cost = 5,
    atk = 4,
    hp = 5,
    mark = """
        战吼：指定1名随从，为你的英雄恢复等同于其攻击力的生命值，并使其攻击力变为0
        """
)
public class HighPriestesskilnara extends FollowCard {

    public void init() {
        setMaxHp(getHp());
        setPlay(new Play(()->info.getAreaFollowsAsGameObj(),false,
            obj->{
                if(obj instanceof FollowCard followCard){
                    ownerPlayer().heal(followCard.getAtk());
                    followCard.setAtk(0);
                }
        }));
    }
}
