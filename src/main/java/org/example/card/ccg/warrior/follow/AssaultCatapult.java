package org.example.card.ccg.warrior.follow;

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
    name = "突袭投石车",
    job = "战士",
    race = {"机械"},
    rarity = CardRarity.BRONZE,
    cost = 4,
    atk = 0,
    hp = 7,
    mark = """
        回合结束时：将牌库1名随从移到墓地，对敌方英雄造成相当于其攻击力的伤害
        """
)
public class AssaultCatapult extends FollowCard {

    public void init() {
        setMaxHp(getHp());

        addEffects(new Effect(this,this, EffectTiming.EndTurn,()->{
            FollowCard deckRandomFollow = ownerPlayer().getDeckRandomFollow();
            if (deckRandomFollow == null) return;// 牌库里没有随从时原来空指针
            deckRandomFollow.removeWhenNotAtArea();
            info.damageEffect(this,enemyLeader(),deckRandomFollow.getAtk());
        }));
    }
}
