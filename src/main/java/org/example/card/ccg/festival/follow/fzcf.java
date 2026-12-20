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
    name = "服装裁缝",
    job = "中立",
    rarity = CardRarity.BRONZE,
    cost = 3,
    atk = 2,
    hp = 2,
    mark = """
        战吼：使场上随机一个友方随从获得本随从的数值
        """
)
public class fzcf extends FollowCard {

    public void init() {
        setMaxHp(getHp());
        setPlay(new Play(()->{
            FollowCard follow = ownerPlayer().getAreaRandomFollowExcept(this);// 不能选到自己
            if(follow!=null) follow.addStatus(getAtk(),getHp());// 场上没有随从时原来空指针
        }));
    }

}
