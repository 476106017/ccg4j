package org.example.card.ccg.rogue.spell;

import lombok.Getter;
import lombok.Setter;
import org.example.card.CardInfo;
import org.example.card.SpellCard;
import org.example.constant.EffectTiming;
import org.example.game.Effect;
import org.example.game.Play;
import org.example.system.util.Lists;

import java.util.List;
import org.example.constant.CardRarity;

@Getter
@Setter
@CardInfo(
    name = "地精烫手山芋",
    job = "潜行者",
    rarity = CardRarity.BRONZE,
    cost = 1,
    mark = """
        将此卡交给对手
        在手牌上回合结束时：对己方主战者造成5点伤害
        """
)
public class GoblinHotPotato extends SpellCard {

    public void init() {
        setPlay(new Play(()->{
            removeWhenNotAtArea();
            enemyPlayer().addHand(this);
            changeOwner();
        }));

        addEffects(new Effect(this,this, EffectTiming.EndTurnAtHand, obj->{
            info.damageEffect(this,ownerLeader(),5);
        }));

    }
}
