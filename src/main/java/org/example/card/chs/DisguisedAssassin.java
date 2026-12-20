package org.example.card.chs;

import lombok.Getter;
import lombok.Setter;
import org.example.card.CardInfo;
import org.example.card.FollowCard;
import org.example.constant.CardRarity;
import org.example.constant.EffectTiming;
import org.example.game.Effect;
import org.example.game.GameObj;

import java.util.ArrayList;
import java.util.List;

/** 变装刺客（r/customhearthstone） */
@Getter
@Setter
@CardInfo(
    name = "变装刺客",
    job = "中立",
    rarity = CardRarity.SILVER,
    cost = 3,
    atk = 3,
    hp = 2,
    mark = """
        缴械（无法攻击）
        我方回合结束时：随机攻击一个友方角色（其他友方随从或我方主战者）
        """
)
public class DisguisedAssassin extends FollowCard {

    public void init() {
        getKeywords().add("缴械");
        addEffects(new Effect(this, this, EffectTiming.EndTurn, obj -> {
            if (!atArea() || getAtk() <= 0) return;
            List<GameObj> targets = new ArrayList<>(ownerPlayer().getAreaFollowsAsGameObj());
            targets.remove(this);
            targets.add(ownerLeader());
            GameObj target = targets.get((int) (Math.random() * targets.size()));
            info.msg(getNameWithOwner() + "卸下伪装，背刺了" + target.getName() + "！");
            attack(target);
        }));
    }
}
