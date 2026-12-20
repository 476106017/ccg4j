package org.example.card.ccg.bishop.follow;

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
public class DeLaFille extends FollowCard {
    private CardRarity rarity = CardRarity.LEGENDARY;
    private String name = "七宝石公主·雷·菲耶";
    private Integer cost = 6;
    private int atk = 5;
    private int hp = 5;
    private String job = "主教";
    private List<String> race = Lists.ofStr();
    private String mark = "入场曲：给予自己的主战者「自己的回合结束时，回复自己的主战者和所有随从1点生命值」的效果。";

    private String subMark = "";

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
