package org.example.card.ccg.neutral.follow;

import lombok.Getter;
import lombok.Setter;
import org.example.card.CardInfo;
import org.example.card.FollowCard;
import org.example.game.Play;
import org.example.system.util.Lists;

import java.util.Comparator;
import java.util.List;
import org.example.constant.CardRarity;

@Getter
@Setter
@CardInfo(
    name = "汉萨",
    job = "中立",
    race = {"野兽"},
    rarity = CardRarity.BRONZE,
    cost = 2,
    atk = 0,
    hp = 2,
    mark = """
        战吼：+X/+0（X是敌方战场随从的最高攻击力）
        """
)
public class Hamsa extends FollowCard {

    public void init() {
        setMaxHp(getHp());
        setPlay(new Play(()->
            enemyPlayer().getAreaFollowsAsFollow().stream()
                .max(Comparator.comparing(FollowCard::getAtk))
                .ifPresent(followCard -> addStatus(followCard.getAtk(),0))
        ));

    }
}
