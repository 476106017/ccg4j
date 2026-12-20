package org.example.card.ccg.rogue.follow;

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
    name = "祖尔金",
    job = "潜行者",
    rarity = CardRarity.BRONZE,
    cost = 6,
    atk = 5,
    hp = 5,
    mark = """
        亡语：如果你的PP>0，则消耗全部PP召还此随从
        """
)
public class Zuljin extends FollowCard {

    public void init() {
        setMaxHp(getHp());

        addEffects((new Effect(this,this, EffectTiming.DeathRattle,
            ()->ownerPlayer().getPpNum()>0,
            ()->{
                ownerPlayer().setPpNum(0);
                ownerPlayer().recall(this);
        })));
    }
}
