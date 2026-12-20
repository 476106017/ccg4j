package org.example.card.ccg.bishop.follow;

import org.example.card.CardInfo;

import lombok.Getter;
import lombok.Setter;
import org.example.card.FollowCard;
import org.example.constant.CardRarity;
import org.example.game.GameObj;
import org.example.game.Play;
import org.example.system.util.Lists;

import java.util.ArrayList;
import java.util.List;

@Getter
@Setter
@CardInfo(
    name = "异端的指导者·贝鲁迪莉亚",
    job = "主教",
    race = {"学园"},
    rarity = CardRarity.GOLD,
    cost = 2,
    atk = 2,
    hp = 2,
    mark = "入场曲:给予1个自己的其他随从「突进」效果。如果该随从为学园随从,则使其+1/+1。"
)
public class Berdylia extends FollowCard {

    @Override
    public void init() {
        setMaxHp(getHp());
        setPlay(new Play(() -> {
            List<GameObj> targets = new ArrayList<>(ownerPlayer().getAreaFollowsAsGameObj());
            targets.remove(this);
            return targets;
        }, true, target -> {
            if (target instanceof FollowCard follow) {
                follow.addKeyword("突进");
                if (follow.getRace().contains("学园")) {
                    follow.addStatus(1, 1);
                }
            }
        }));
    }
}
