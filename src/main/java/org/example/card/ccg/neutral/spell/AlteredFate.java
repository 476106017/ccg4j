package org.example.card.ccg.neutral.spell;

import lombok.Getter;
import lombok.Setter;
import org.example.card.CardInfo;
import org.example.card.SpellCard;
import org.example.game.Play;
import org.example.system.util.Lists;

import java.util.List;
import org.example.constant.CardRarity;

@Getter
@Setter
@CardInfo(
    name = "崭新的命运",
    job = "中立",
    rarity = CardRarity.SILVER,
    cost = 2,
    mark = """
        舍弃全部手牌，并抽取与「舍弃的张数」等量的卡片。
        """
)
public class AlteredFate extends SpellCard {

    public void init() {
        setPlay(new Play(()->{
            final int size = ownerPlayer().getHand().size();
            ownerPlayer().abandon(ownerPlayer().getHandCopy());
            ownerPlayer().draw(size);
        }));
    }

}
