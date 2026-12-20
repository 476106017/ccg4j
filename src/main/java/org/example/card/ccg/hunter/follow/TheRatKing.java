package org.example.card.ccg.hunter.follow;

import lombok.Getter;
import lombok.Setter;
import org.example.card.CardInfo;
import org.example.card.AreaCard;
import org.example.card.Card;
import org.example.card.FollowCard;
import org.example.constant.EffectTiming;
import org.example.game.Effect;
import org.example.system.util.Lists;

import java.util.List;
import org.example.constant.CardRarity;

@Getter
@Setter
@CardInfo(
    name = "鼠王",
    job = "猎人",
    race = {"野兽"},
    rarity = CardRarity.BRONZE,
    cost = 5,
    atk = 5,
    hp = 5,
    mark = """
        亡语：主战者获得唯一效果【注能(5)：召还鼠王，并失去该效果】
        """
)
public class TheRatKing extends FollowCard {

    public void init() {
        setMaxHp(getHp());
        addEffects((new Effect(this,this, EffectTiming.DeathRattle, obj->{
            ownerLeader().addEffect(new Effect(
                this,ownerLeader(), EffectTiming.Charge, card ->{
                    if(card instanceof FollowCard){
                        ownerPlayer().count("RAT_KING");
                        if(ownerPlayer().getCount("RAT_KING")>=5){
                            List<Card> shuwang = ownerPlayer().getGraveyard().stream().filter(card1 ->
                                card1 instanceof FollowCard && card1.getName().equals("鼠王")).toList();
                            if(!shuwang.isEmpty()){
                                ownerPlayer().recall((AreaCard) shuwang.get(0));
                            }
                            // 失去该效果
                            ownerLeader().getEffects().removeAll(ownerLeader().getEffectsFrom(this));
                        }
                    }
            }),true);
        })));
    }

}
