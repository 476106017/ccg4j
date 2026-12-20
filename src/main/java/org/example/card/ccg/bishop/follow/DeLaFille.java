package org.example.card.ccg.bishop.follow;

import org.example.card.CardInfo;

import lombok.Getter;
import lombok.Setter;
import org.example.card.FollowCard;
import org.example.constant.CardRarity;
import org.example.constant.EffectTiming;
import org.example.game.Effect;
import org.example.game.Play;
import org.example.system.util.FunctionN;
import org.example.system.util.Lists;

import java.util.List;

@Getter
@Setter
@CardInfo(
    name = "七宝石公主·雷·菲耶",
    job = "主教",
    rarity = CardRarity.LEGENDARY,
    cost = 6,
    atk = 5,
    hp = 5,
    mark = "入场曲：给予自己的主战者「自己的回合结束时，回复自己的主战者和所有随从1点生命值」的效果。"
)
public class DeLaFille extends FollowCard {


    @Override
    public void init() {
        setMaxHp(getHp());
        setPlay(new Play((FunctionN) () -> {
            ownerLeader().addEffect(new Effect(this, ownerLeader(), EffectTiming.EndTurn, card -> {
                // 回复主战者
                ownerPlayer().heal(1);
                // 回复所有随从
                ownerPlayer().getAreaFollowsAsFollow().forEach(f -> {
                    f.heal(1);
                });
            }));
            info.msg(ownerPlayer().getName() + "获得了雷·菲耶的主战者效果！");
        }));
    }
}
