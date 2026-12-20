package org.example.card.ccg.druid.spell;

import lombok.Getter;
import lombok.Setter;
import org.example.card.CardInfo;
import org.example.card.Card;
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
    name = "雷霆绽放",
    job = "德鲁伊",
    rarity = CardRarity.SILVER,
    cost = 0,
    mark = """
        使用下回合的两个法力水晶
        """
)
public class LightningBloom extends SpellCard {

    public void init() {
        setPlay(new Play(()->{
            ownerPlayer().addPp(2);
            ownerLeader().addEffect(new Effect(this,ownerLeader(),
                EffectTiming.BeginTurn,3,()-> ownerPlayer().addPp(-2)), false);
        }));
    }

}
