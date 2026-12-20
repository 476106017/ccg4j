package org.example.card._derivant;

import lombok.Getter;
import lombok.Setter;
import org.example.card.SpellCard;
import org.example.card.FollowCard;
import org.example.constant.CardRarity;
import org.example.game.GameObj;
import org.example.game.Play;
import org.example.system.util.Lists;
import org.example.game.Leader;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;

@Getter
@Setter
public class RepairMode extends SpellCard {
    private CardRarity rarity = CardRarity.TOKEN;
    private String name = "修复模式";
    private Integer cost = 1;
    private String job = "主教";
    private List<String> race = Lists.ofStr("机械");
    private String mark = "回复自己的随从或主战者1点生命值。";

    private String subMark = "";

    @Override
    public void init() {
        setPlay(new Play((Supplier<List<GameObj>>) () -> {
            List<GameObj> targets = new ArrayList<>(ownerPlayer().getAreaFollowsAsGameObj());
            targets.add(ownerPlayer().getLeader());
            return targets;
        }, true, target -> {
            if (target instanceof FollowCard follow) {
                follow.heal(1);
            } else if (target instanceof Leader) {
                ownerPlayer().heal(1);
            }
        }));
    }
}
