package org.example.card._derivant;

import org.example.card.CardInfo;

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
@CardInfo(name = "修复模式", job = "主教", race = {"机械"}, rarity = CardRarity.TOKEN, cost = 1, mark = "回复自己的随从或主战者1点生命值。")
public class RepairMode extends SpellCard {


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
