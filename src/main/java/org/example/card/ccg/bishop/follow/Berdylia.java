package org.example.card.ccg.bishop.follow;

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
public class Berdylia extends FollowCard {
    private CardRarity rarity = CardRarity.GOLD;
    private String name = "异端的指导者·贝鲁迪莉亚";
    private Integer cost = 2;
    private int atk = 2;
    private int hp = 2;
    private String job = "主教";
    private List<String> race = Lists.ofStr("学园");
    private String mark = "入场曲:给予1个自己的其他随从「突进」效果。如果该随从为学园随从,则使其+1/+1。";
    private String subMark = "";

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
