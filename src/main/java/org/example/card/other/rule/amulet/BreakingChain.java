package org.example.card.other.rule.amulet;

import lombok.Getter;
import lombok.Setter;
import org.example.card.CardInfo;
import org.example.card.AmuletCard;
import org.example.constant.EffectTiming;
import org.example.game.Effect;
import org.example.system.util.Lists;

import java.util.List;
import org.example.constant.CardRarity;

@Getter
@Setter
@CardInfo(
    name = "连锁终结",
    job = "游戏规则",
    rarity = CardRarity.BRONZE,
    cost = 4,
    mark = """
        若此卡在场上，本场游戏无法连锁
        """,
    subMark = "连锁：由于触发能力而导致触发其他的能力"
)
public class BreakingChain extends AmuletCard {

    public void init() {
        addEffects((new Effect(this,this, EffectTiming.WhenAtArea, obj->{
            info.setCanChain(false);
        })));
        addEffects((new Effect(this,this, EffectTiming.WhenNoLongerAtArea, obj->{
            info.setCanChain(true);
        })));
    }
}
