package org.example.card.ccg.druid.follow;

import lombok.Getter;
import lombok.Setter;
import org.example.card.CardInfo;
import org.example.card.FollowCard;
import org.example.constant.EffectTiming;
import org.example.game.Effect;
import org.example.system.util.Lists;

import java.util.List;
import org.example.constant.CardRarity;

@Getter
@Setter
@CardInfo(
    name = "死亡之影艾维娜",
    job = "德鲁伊",
    rarity = CardRarity.BRONZE,
    cost = 5,
    atk = 7,
    hp = 3,
    mark = """
        入场时：如果牌堆没有卡牌，手牌费用全部变为0
        """
)
public class AvianaDeathshadow extends FollowCard {

    public void init() {
        setMaxHp(getHp());
        addEffects((new Effect(this,this,
            EffectTiming.Entering, () -> {
            if(ownerPlayer().getDeck().isEmpty()) {
                ownerPlayer().getHand().forEach(card -> card.setCost(0));
            }
        })));
    }
}
