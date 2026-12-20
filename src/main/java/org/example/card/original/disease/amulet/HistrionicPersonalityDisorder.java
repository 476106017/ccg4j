package org.example.card.original.disease.amulet;

import lombok.Getter;
import lombok.Setter;
import org.example.card.CardInfo;
import org.example.card.AmuletCard;
import org.example.card.FollowCard;
import org.example.card.SpellCard;
import org.example.constant.EffectTiming;
import org.example.game.Effect;
import org.example.system.util.Lists;

import java.util.List;
import org.example.constant.CardRarity;

@Getter
@Setter
@CardInfo(
    name = "戏剧化人格障碍",
    job = "疾病",
    rarity = CardRarity.GOLD,
    cost = 2,
    mark = """
        使用法术时，我方场上所有随从获得+1/-1
        使用随从时，我方场上所有随从获得-1/+1
        亡语：破坏我方场上所有随从
        """
)
public class HistrionicPersonalityDisorder extends AmuletCard {

    public void init() {
        setCountDown(3);
        addEffects((new Effect(this,this, EffectTiming.WhenPlay,
            card-> card instanceof SpellCard || card instanceof FollowCard,
            card->{
                if(card instanceof SpellCard){
                    ownerPlayer().getAreaFollowsAsFollow().forEach(followCard -> followCard.addStatus(1,-1));
                }
                if(card instanceof FollowCard){
                    ownerPlayer().getAreaFollowsAsFollow().forEach(followCard -> followCard.addStatus(-1,1));
                }
            })));
        addEffects((new Effect(this,this, EffectTiming.DeathRattle, obj->{
            destroy(ownerPlayer().getAreaFollows());
        })));
    }

}
