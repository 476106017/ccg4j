package org.example.card.ccg.druid.spell;

import lombok.Getter;
import lombok.Setter;
import org.example.card.CardInfo;
import org.example.card.SpellCard;
import org.example.constant.EffectTiming;
import org.example.game.Effect;
import org.example.game.Leader;
import org.example.game.Play;
import org.example.system.util.Lists;

import java.util.List;
import org.example.constant.CardRarity;

@Getter
@Setter
@CardInfo(
    name = "关键一抽",
    job = "德鲁伊",
    rarity = CardRarity.SILVER,
    cost = 3,
    mark = """
        揭示：对战开始时
        抽1张费用为5的卡牌
        """
)
public class TheKeyDraw extends SpellCard {

    public void init() {
        setPlay(new Play(()-> ownerPlayer().draw(p->p.getCost()==5)));
        addEffects(new Effect(this,this, EffectTiming.InvocationBegin,
            ()->true,()->{}));
    }

}
