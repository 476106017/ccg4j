package org.example.card.ccg.bishop.follow;

import org.example.card.CardInfo;

import lombok.Getter;
import lombok.Setter;
import org.example.card.FollowCard;
import org.example.constant.CardRarity;
import org.example.constant.EffectTiming;
import org.example.game.Effect;
import org.example.system.util.Lists;

import java.util.List;

@Getter
@Setter
@CardInfo(
    name = "赛特",
    job = "主教",
    rarity = CardRarity.GOLD,
    cost = 8,
    atk = 5,
    hp = 5,
    mark = "剧毒 守护 不可被能力选中\n回合结束时：回复自己的主战者3点生命值。"
)
public class Sait extends FollowCard {


    @Override
    public void init() {
        setMaxHp(getHp());
        getKeywords().add("剧毒");
        getKeywords().add("守护");
        getKeywords().add("不可被能力选中");

        addEffects(new Effect(this, this, EffectTiming.EndTurn, card -> {
            info.msg(getNameWithOwner() + "的效果发动！");
            ownerPlayer().heal(3);
        }));
    }
}
