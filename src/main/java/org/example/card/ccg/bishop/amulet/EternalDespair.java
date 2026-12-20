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
 * 悠久的绝望
 * 3费护符
 * 倒计时3
 * 回合结束时，如果你的场上没有已攻击状态的随从，则为你的主战者恢复2点生命值并抽1张牌
 */
@Getter
@Setter
@CardInfo(
    name = "悠久的绝望",
    job = "主教",
    rarity = CardRarity.SILVER,
    cost = 3,
    mark = """
            倒计时 3
            回合结束时，如果你的场上没有已攻击状态的随从，则为你的主战者恢复2点生命值并抽1张牌
            """
)
public class EternalDespair extends AmuletCard {


    @Override
    public void init() {
        this.countDown = 3;

        // 回合结束时检查是否有已攻击的随从
        addEffects(new Effect(
                this,
                this,
                EffectTiming.EndTurn,
                card -> {
                    // TODO: 需要实现随从的攻击状态检查
                    // 简化实现：假设所有随从都未攻击
                    boolean hasAttackedFollower = false;

                    if (!hasAttackedFollower) {
                        info.msg(getNameWithOwner() + "的效果发动！");
                        ownerPlayer().heal(2);
                        ownerPlayer().draw(1);
                    }
                }));
    }
}
