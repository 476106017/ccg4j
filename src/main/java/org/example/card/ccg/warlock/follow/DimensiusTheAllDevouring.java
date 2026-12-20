package org.example.card.ccg.warlock.follow;

import lombok.Getter;
import lombok.Setter;
import org.example.card.CardInfo;
import org.example.card.FollowCard;
import org.example.constant.EffectTiming;
import org.example.game.Effect;
import org.example.game.Leader;
import org.example.system.util.Lists;

import java.util.List;
import org.example.constant.CardRarity;

@Getter
@Setter
@CardInfo(
    name = "诸界吞噬者迪蒙修斯",
    job = "术士",
    race = {"恶魔"},
    rarity = CardRarity.BRONZE,
    cost = 10,
    atk = 10,
    hp = 10,
    mark = """
        瞬念召唤：对战开始时，除外该随从，并在超抽时重新召唤
        """
)
public class DimensiusTheAllDevouring extends FollowCard {

    private boolean canSummon = true;

    public void init() {
        setMaxHp(getHp());
        addEffects((new Effect(this,this, EffectTiming.InvocationBegin,
            ()->true,
            ()->{
                info.exile(this);
                Leader leader = ownerLeader();
                leader.addEffect(new Effect(this,leader, EffectTiming.WhenOverDraw,damage->{
                    if(canSummon){
                        ownerPlayer().summon(this);
                        canSummon = false;
                    }
                }), true);
            })));
    }
}
