package org.example.card.ccg.vampire.spell;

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
    name = "无尽契约",
    job = "吸血鬼",
    rarity = CardRarity.BRONZE,
    cost = 1,
    mark = """
        抽取2张卡片。
        本回合结束时，随机舍弃2张自己的手牌。
        """
)
public class EternalContract extends SpellCard {

    public void init() {
        setPlay(new Play(()->{
            ownerPlayer().draw(2);
            ownerLeader().addEffect(new Effect(this,this, EffectTiming.EndTurn,2,
                ()->ownerPlayer().abandon(2)),false);
        }));
    }

}
