package org.example.card.lol.follow;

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
    name = "无极剑圣",
    job = "英雄联盟",
    rarity = CardRarity.SILVER,
    cost = 5,
    atk = 4,
    hp = 4,
    mark = """
    击杀时：重置攻击次数
    """
)
public class MasterYi extends FollowCard {

    public void init() {
        setMaxHp(getHp());
        getKeywords().add("疾驰");
        addEffects(new Effect(this,this, EffectTiming.WhenKill, obj->{
            setTurnAttack(0);
        }));
    }
}
