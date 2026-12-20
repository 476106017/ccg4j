package org.example.card.ccg.mage.spell;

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
    name = "魔术戏法",
    job = "法师",
    rarity = CardRarity.BRONZE,
    cost = 1,
    mark = """
        发现1张费用不大于2的法术卡
        """
)
public class MagicTrick extends SpellCard {

    public void init() {
        setPlay(new Play(()->{
            ownerPlayer().discoverCard(card -> card instanceof SpellCard && card.getCost() <= 2,
                prototype-> ownerPlayer().addHand(prototype.copyBy(ownerPlayer())));
        }));
    }

}
