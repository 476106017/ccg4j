package org.example.card.ccg.necromancer.follow;

import lombok.Getter;
import lombok.Setter;
import org.example.card.CardInfo;
import org.example.card.Card;
import org.example.card.FollowCard;
import org.example.constant.EffectTiming;
import org.example.game.Effect;
import org.example.game.Play;
import org.example.system.util.Lists;

import java.util.Comparator;
import java.util.List;
import org.example.constant.CardRarity;

@Getter
@Setter
@CardInfo(
    name = "冥河的流葬",
    job = "死灵术士",
    rarity = CardRarity.BRONZE,
    cost = 6,
    atk = 4,
    hp = 5,
    mark = """
        战吼：葬送牌堆中消费最高的随从，亡灵召还：10，但在回合结束时死亡
        """
)
public class StygianDemise extends FollowCard {

    public void init() {
        setMaxHp(getHp());
        setPlay(new Play(()->{
            List<Card> deckBy = ownerPlayer().getDeckBy(card -> card instanceof FollowCard followCard
                && followCard.getCost().equals(
                ownerPlayer().getDeck().stream().filter(deckCard -> deckCard instanceof FollowCard)
                    .map(Card::getCost).max(Comparator.naturalOrder()).orElse(-1))
            );
            if(deckBy.size()>0){
                ownerPlayer().recall(10,followCard -> followCard.addEffects(
                    (new Effect(this,this, EffectTiming.EndTurn, this::death))));
            }
        }));
    }
}
