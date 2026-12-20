package org.example.card.passive;

import lombok.Getter;
import lombok.Setter;
import org.example.card.CardInfo;
import org.example.card.Card;
import org.example.card.FollowCard;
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
    name = "卡德加的占卜宝珠",
    job = "被动",
    rarity = CardRarity.BRONZE,
    cost = 3,
    mark = """
        你的法术的法力值消耗减少1点。
        """
)
public class KhadgarsScryingOrb extends SpellCard {

    public void init() {
        setPlay(new Play(()->{
            final List<Card> follows = ownerPlayer().getHandBy(p -> p instanceof SpellCard);
            follows.forEach(card -> {
                card.addCost(-1);
            });
            ownerLeader().addEffect(new Effect(this,ownerLeader(), EffectTiming.WhenAddHand,
                obj->{
                    List<Card> list = (List<Card>) obj;
                    return list.stream().anyMatch(card -> card instanceof SpellCard);
                },
                obj->{
                    List<Card> list = (List<Card>) obj;
                    list.stream().filter(card -> card instanceof SpellCard).forEach(card -> {
                        card.addCost(-1);
                    });
                }
            ));
        }));
    }

}
