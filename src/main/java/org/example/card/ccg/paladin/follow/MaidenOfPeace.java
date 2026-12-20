package org.example.card.ccg.paladin.follow;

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
    name = "和平圣女",
    job = "圣骑士",
    race = {"人类"},
    rarity = CardRarity.GOLD,
    cost = 3,
    atk = 0,
    hp = 5,
    mark = """
        亡语：结束进行中的回合
        """
)
public class MaidenOfPeace extends FollowCard {

    public void init() {
        setMaxHp(getHp());
        getKeywords().add("守护");
        addEffects(new Effect(this,this, EffectTiming.DeathRattle,()->{
            info.endTurnOfCommand();
        }));
    }
}
