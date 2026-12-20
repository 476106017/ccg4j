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
    name = "机械隼",
    job = "主教",
    race = {"机械"},
    rarity = CardRarity.BRONZE,
    cost = 2,
    atk = 2,
    hp = 1,
    mark = "入场曲:给予1个自己的机械随从「突进」效果。"
)
public class MachineFalcon extends FollowCard {

    @Override
    public void init() {
        setMaxHp(getHp());
        setPlay(new Play(() -> ownerPlayer().getAreaFollowsAsGameObj().stream()
                .filter(c -> c != this && c instanceof FollowCard && ((FollowCard) c).getRace().contains("机械"))
                .toList(),
                true, target -> {
                    if (target instanceof FollowCard follow) {
                        follow.addKeyword("突进");
                    }
                }));
    }
}
