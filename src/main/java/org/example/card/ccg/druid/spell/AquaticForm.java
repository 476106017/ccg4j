package org.example.card.ccg.druid.spell;

import lombok.Getter;
import lombok.Setter;
import org.example.card.CardInfo;
import org.example.card.Card;
import org.example.card.SpellCard;
import org.example.game.Play;
import org.example.system.util.Lists;

import java.util.List;
import org.example.constant.CardRarity;

@Getter
@Setter
@CardInfo(
    name = "水栖形态",
    job = "德鲁伊",
    rarity = CardRarity.SILVER,
    cost = 0,
    mark = """
        探底。如果你在本回合中有足够的法力值使用选中的牌，则抽取这张牌。
        """
)
public class AquaticForm extends SpellCard {

    public void init() {
        setPlay(new Play(()->{
            final List<Card> deck = ownerPlayer().getDeck();
            final List<Card> tail = deck.subList(Math.max(deck.size() - 3, 0), deck.size());
            ownerPlayer().discoverCard(tail,discoverCard ->{
                discoverCard.removeWhenNotAtArea();
                if(discoverCard.getCost()>ownerPlayer().getPpNum()){
                    ownerPlayer().getDeck().add(0,discoverCard);
                }else {
                    ownerPlayer().addHand(discoverCard);
                }
            });
        }));
    }

}
