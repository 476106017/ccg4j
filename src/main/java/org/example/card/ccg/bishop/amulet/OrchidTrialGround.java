package org.example.card.ccg.bishop.amulet;

import org.example.card.CardInfo;

import lombok.Getter;
import lombok.Setter;
import org.example.card.AmuletCard;
import org.example.constant.CardRarity;
import org.example.constant.EffectTiming;
import org.example.game.Effect;
import org.example.system.util.Lists;

import java.util.List;

/**
 * 兰花的试炼场
 * 1费护符
 * 倒计时1
 * 入场时：为你的主战者恢复1点生命值
 * 离场时：为你的主战者恢复1点生命值
 * （简化版：移除抉择机制）
 */
@Getter
@Setter
@CardInfo(
    name = "兰花的试炼场",
    job = "主教",
    rarity = CardRarity.BRONZE,
    cost = 1,
    mark = """
            倒计时 1
            入场时：为你的主战者恢复1点生命值
            离场时：为你的主战者恢复1点生命值
            """
)
public class OrchidTrialGround extends AmuletCard {


    @Override
    public void init() {
        this.countDown = 1;

        // 入场时回复
        addEffects(new Effect(
                this,
                this,
                EffectTiming.Entering,
                card -> {
                    ownerPlayer().heal(1);
                }));

        // 离场时回复
        addEffects(new Effect(
                this,
                this,
                EffectTiming.Leaving,
                card -> {
                    ownerPlayer().heal(1);
                }));
    }
}
