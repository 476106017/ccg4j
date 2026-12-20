package org.example.card.ccg.neutral.follow;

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
    name = "寒光智者",
    job = "中立",
    race = {"鱼人"},
    rarity = CardRarity.BRONZE,
    cost = 3,
    atk = 1,
    hp = 2,
    mark = """
        战吼：每个玩家抽2张牌
        """
)
public class ColdlightOracle extends FollowCard {

    public void init() {
        setMaxHp(getHp());
        setPlay(new Play(() -> {
                ownerPlayer().draw(2);
                enemyPlayer().draw(2);
            }));
    }
}
