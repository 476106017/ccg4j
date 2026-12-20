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
    name = "愿望的实现",
    job = "法师",
    rarity = CardRarity.BRONZE,
    cost = 9,
    mark = """
        魔力增幅 消费-1
        抽取3张卡片。
        """
)
public class DreamComeTrue extends SpellCard {

    public void init() {
        addEffects((new Effect(this,this,
            EffectTiming.Boost,obj->obj instanceof SpellCard, obj -> addCost(-1))));
        setPlay(new Play(()->{
            ownerPlayer().draw(3);
        }));
    }

}
