package org.example.card.ccg.bishop.follow;

import lombok.Getter;
import lombok.Setter;
import org.example.card.FollowCard;
import org.example.constant.CardRarity;
import org.example.constant.EffectTiming;
import org.example.game.Effect;
import org.example.game.Play;
import org.example.system.util.Lists;

import java.util.List;

@Getter
@Setter
public class FoxPriest extends FollowCard {
    private CardRarity rarity = CardRarity.GOLD;
    private String name = "月狐神官";
    private Integer cost = 3;
    private int atk = 2;
    private int hp = 3;
    private String job = "主教";
    private List<String> race = Lists.ofStr();
    private String mark = "入场曲：回复自己的主战者2点生命值。给予自己的主战者「自己的回合结束时，回复自己的主战者1点生命值」的效果。";
    private String subMark = "";

    @Override
    public void init() {
        setMaxHp(getHp());
        setPlay(new Play(() -> {
            ownerPlayer().heal(2);
            ownerLeader().addEffect(new Effect(
                    this,
                    ownerLeader(),
                    EffectTiming.EndTurn,
                    -1,
                    card -> {
                        info.msg(getName() + "的主战者效果发动！");
                        ownerPlayer().heal(1);
                    }));
        }));
    }
}
