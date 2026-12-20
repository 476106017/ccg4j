package org.example.card.ccg.necromancer.spell;

import lombok.Getter;
import lombok.Setter;
import org.example.card.CardInfo;
import org.example.card.Card;
import org.example.card.FollowCard;
import org.example.card.SpellCard;
import org.example.card._derivant.Derivant;
import org.example.card.ccg.fairy.spell.ForestGenesis;
import org.example.constant.EffectTiming;
import org.example.game.Effect;
import org.example.game.Play;
import org.example.system.util.Lists;

import java.util.ArrayList;
import java.util.List;
import org.example.constant.CardRarity;

@Getter
@Setter
@CardInfo(
    name = "天灾谷物",
    job = "死灵术士",
    rarity = CardRarity.BRONZE,
    cost = 1,
    mark = """
        墓地+3
        将4张谷物箱洗入牌堆
        """
)
public class PlaguedGrain extends SpellCard {

    public void init() {
        setPlay(new Play(()->ownerPlayer().getAreaFollowsAsGameObj(),
            true,
            obj->{
                ownerPlayer().countToGraveyard(3);
                List<Card> addCards = new ArrayList<>();
                addCards.add(createCard(Crate.class));
                addCards.add(createCard(Crate.class));
                addCards.add(createCard(Crate.class));
                addCards.add(createCard(Crate.class));
                ownerPlayer().addDeck(addCards);
            }));
    }

    @Getter
    @Setter
    @CardInfo(
        name = "谷物箱",
        job = "死灵术士",
        rarity = CardRarity.BRONZE,
        cost = 2,
        mark = """
        抽到时自动施放
        召唤1个僵尸，抽1张牌
        """
    )
    public static class Crate extends SpellCard {

        public void init() {
            setPlay(new Play(()->{
                ownerPlayer().summon(createCard(Derivant.Zombie.class));
                ownerPlayer().draw(1);
            }));

            addEffects((new Effect(this,this, EffectTiming.WhenDrawn,this::autoPlay)));
        }

    }

}
