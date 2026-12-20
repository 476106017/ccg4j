package org.example.card.ccg.festival.spell;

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
    name = "悦耳金属",
    job = "死灵术士",
    rarity = CardRarity.BRONZE,
    cost = 3,
    mark = """
        随机使手牌中4张随从获得+2/+2（每回合切换）
        """
)
public class yejs extends SpellCard {

    public void init() {
        addEffects(new Effect(this,this, EffectTiming.BeginTurnAtHand, obj->{
            info.exile(this);
            ownerPlayer().addHand(createCard(cejs.class));
        }));

        setPlay(new Play(
            () -> {
                Lists.randOf(ownerPlayer().getHandFollows(),4)
                    .forEach(followCard -> {
                        followCard.addStatus(2,2);
                });
            }));
    }

    @Getter
    @Setter
    @CardInfo(
        name = "刺耳金属",
        job = "死灵术士",
        rarity = CardRarity.BRONZE,
        cost = 3,
        mark = """
        随机使手牌中2张随从获得+4/+4（每回合切换）
        """
    )
    public static class cejs extends SpellCard {

        public void init() {
            addEffects(new Effect(this,this, EffectTiming.BeginTurnAtHand, obj->{
                info.exile(this);
                ownerPlayer().addHand(createCard(yejs.class));
            }));

            setPlay(new Play(
                () -> {
                    Lists.randOf(ownerPlayer().getHandFollows(),2)
                        .forEach(followCard -> {
                            followCard.addStatus(4,4);
                        });
                }));
        }

    }
}
