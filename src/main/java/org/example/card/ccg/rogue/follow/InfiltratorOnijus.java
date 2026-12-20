package org.example.card.ccg.rogue.follow;

import org.example.card.CardInfo;
import org.example.card.HiddenCard;
import lombok.Getter;
import lombok.Setter;
import org.example.card.FollowCard;
import org.example.game.Play;
import org.example.system.util.Lists;

import java.util.List;
import org.example.constant.CardRarity;

@HiddenCard("需要牌库、手牌、战场各有2张以上才生效")
@Getter
@Setter
@CardInfo(
    name = "渗透者奥妮朱思",
    job = "潜行者",
    rarity = CardRarity.BRONZE,
    cost = 2,
    atk = 2,
    hp = 2,
    mark = """
        战吼:如果你的牌库、手牌和战场均有2个以上渗透者奥妮朱思，获得游戏胜利。
        """
)
public class InfiltratorOnijus extends FollowCard {

    public void init() {
        setMaxHp(getHp());
        setPlay(new Play(()->{
                if(ownerPlayer().getDeckBy(card -> card instanceof InfiltratorOnijus).size()>1
                && ownerPlayer().getHandBy(card -> card instanceof InfiltratorOnijus).size()>1
                && ownerPlayer().getAreaBy(card -> card instanceof InfiltratorOnijus).size()>1){
                    info.gameset(ownerPlayer());
                }
            }));
    }
}
