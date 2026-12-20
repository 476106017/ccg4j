package org.example.card.ccg.neutral.follow;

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
    name = "萨贝里安",
    job = "中立",
    race = {"龙"},
    rarity = CardRarity.GOLD,
    cost = 9,
    atk = 4,
    hp = 12,
    mark = """
        若此卡在场上，敌方随从无法触发战吼
        """
)
public class Sabellian extends FollowCard {

    public void init() {
        setMaxHp(getHp());
        addEffects((new Effect(this,this, EffectTiming.WhenAtArea, obj->{
            enemyPlayer().setCanFanfare(false);
        })));
        addEffects((new Effect(this,this, EffectTiming.WhenNoLongerAtArea, obj->{
            enemyPlayer().setCanFanfare(true);
        })));

    }
}
