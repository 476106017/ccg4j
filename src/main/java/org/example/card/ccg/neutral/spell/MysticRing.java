package org.example.card.ccg.neutral.spell;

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
    name = "神秘的戒指",
    job = "中立",
    race = {"财宝"},
    rarity = CardRarity.BRONZE,
    cost = 1,
    mark = """
        返回1张手牌到牌堆
        抽1张牌
        """
)
public class MysticRing extends SpellCard {

    public int target = 1;

    public void init() {
        setPlay(new Play(()->
            ownerPlayer().getHandAsGameObjBy(card -> card!=this),
            true,
            obj->{
                Card target = (Card)obj;
                ownerPlayer().backToDeck(target);
                ownerPlayer().draw(1);
            }));
    }

}
