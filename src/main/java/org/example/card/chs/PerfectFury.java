package org.example.card.chs;

import lombok.Getter;
import lombok.Setter;
import org.example.card.CardInfo;
import org.example.card.FollowCard;
import org.example.constant.CardRarity;
import org.example.constant.EffectTiming;
import org.example.game.Effect;
import org.example.game.Leader;

/** 完美暴怒者（r/customhearthstone） */
@Getter
@Setter
@CardInfo(
    name = "完美暴怒者",
    job = "中立",
    race = {"元素"},
    rarity = CardRarity.GOLD,
    cost = 6,
    atk = 5,
    hp = 1,
    mark = """
        亡语：主战者获得效果【当双方战场上都没有随从时，再次召唤完美暴怒者】
        """
)
public class PerfectFury extends FollowCard {

    public void init() {
        addEffects(new Effect(this, this, EffectTiming.DeathRattle, obj -> {
            Leader leader = ownerLeader();
            Effect[] wait = new Effect[1];
            wait[0] = new Effect(this, leader, EffectTiming.WhenBoardsCleared, o -> {
                leader.getEffects().remove(wait[0]);
                leader.getAffectingCards().remove(this);
                info.msg("双方战场都空了，" + ownerPlayer().getName() + "的完美暴怒者再次现身！");
                ownerPlayer().summon(leader.createCard(PerfectFury.class));
            });
            leader.addEffect(wait[0], false);// 死了几只就等几只
        }));
    }
}
