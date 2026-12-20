package org.example.card.ccg.bishop.follow;

import org.example.card.CardInfo;

import lombok.Getter;
import lombok.Setter;
import org.example.card.FollowCard;
import org.example.constant.CardRarity;
import org.example.game.Play;
import org.example.system.util.Lists;

import java.util.List;

@Getter
@Setter
@CardInfo(
    name = "温情的兔耳治愈师",
    job = "主教",
    rarity = CardRarity.BRONZE,
    cost = 1,
    atk = 1,
    hp = 2,
    mark = "入场曲：回复自己的主战者1点生命值。"
)
public class TenderRabbitHealer extends FollowCard {

    @Override
    public void init() {
        setMaxHp(getHp());
        setPlay(new Play(() -> {
            ownerPlayer().heal(1);
        }));
    }
}
