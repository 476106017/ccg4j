package org.example.card.ccg.sts.amulet;

import lombok.Getter;
import lombok.Setter;
import org.example.card.CardInfo;
import org.example.card.AmuletCard;
import org.example.constant.EffectTiming;
import org.example.game.Effect;
import org.example.system.util.Lists;

import java.util.List;

import static org.example.constant.CounterKey.PLAY_NUM;
import org.example.constant.CardRarity;

@Getter
@Setter
@CardInfo(
    name = "时间吞噬者",
    job = "杀戮尖塔",
    rarity = CardRarity.BRONZE,
    cost = 0,
    mark = """
        当打出第12张牌以上时，回复PP到最大值并受到疲劳伤害
        """
)
public class TimeEater extends AmuletCard {

    public void init() {
        addEffects((new Effect(this,this, EffectTiming.WhenPlay,
            ()->ownerPlayer().getCount(PLAY_NUM)>=11,
            ()->{
                ownerPlayer().setPpNum(ownerPlayer().getPpMax());
                ownerPlayer().wearyDamaged();
        })));
    }
}
