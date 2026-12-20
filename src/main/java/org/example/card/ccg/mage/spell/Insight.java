package org.example.card.ccg.mage.spell;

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
    name = "智慧之光",
    job = "法师",
    rarity = CardRarity.BRONZE,
    cost = 1,
    mark = """
        抽1张牌
        """
)
public class Insight extends SpellCard {

    public void init() {
        setPlay(new Play(()->{
            ownerPlayer().draw(1);
        }));
    }
}
