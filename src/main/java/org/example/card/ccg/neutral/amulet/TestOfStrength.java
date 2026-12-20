package org.example.card.ccg.neutral.amulet;

import lombok.Getter;
import lombok.Setter;
import org.example.card.CardInfo;
import org.example.card.AmuletCard;
import org.example.card.AreaCard;
import org.example.card.FollowCard;
import org.example.constant.EffectTiming;
import org.example.game.Effect;
import org.example.system.util.Lists;

import java.util.ArrayList;
import java.util.List;
import org.example.constant.CardRarity;

@Getter
@Setter
@CardInfo(
    name = "阿秋霸",
    job = "中立",
    rarity = CardRarity.BRONZE,
    cost = 3,
    mark = """
        场上全部随从具有【守护】
        """
)
public class TestOfStrength extends AmuletCard {

    List<FollowCard> effectFollows = new ArrayList<>();

    public void init() {
        setCountDown(2);
        addEffects((new Effect(this,this, EffectTiming.WhenAtArea, obj->{
            ownerPlayer().getAreaFollowsAsFollow().forEach(this::sh);
            enemyPlayer().getAreaFollowsAsFollow().forEach(this::sh);
        })));
        addEffects((new Effect(this,this,
            EffectTiming.WhenSummon,areaCard -> sh(((List<AreaCard>)areaCard)))));
        addEffects((new Effect(this,this,
            EffectTiming.WhenEnemySummon,areaCard -> sh(((List<AreaCard>)areaCard)))));
        addEffects((new Effect(this,this, EffectTiming.WhenNoLongerAtArea, obj->
            effectFollows.forEach(((followCard) -> followCard.removeKeyword("守护")))
        )));
    }

    private void sh(List<AreaCard> areaCards){
        areaCards.forEach(this::sh);
    }
    private void sh(AreaCard areaCard){
        if(areaCard instanceof FollowCard followCard){
            followCard.addKeyword("守护");
            effectFollows.add(followCard);
        }
    }
}
