package org.example.card.ccg.vampire.spell;

import lombok.Getter;
import lombok.Setter;
import org.example.card.CardInfo;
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
    name = "涂抹杀意",
    job = "吸血鬼",
    rarity = CardRarity.BRONZE,
    cost = 1,
    mark = """
        被舍弃时：下个自己的回合开始时，抽取1张卡片。
        给予1个自己的吸血鬼从者剧毒效果。
        """
)
public class MurderousApplication extends SpellCard {

    public void init() {
        addEffects((new Effect(this,this, EffectTiming.WhenAbandoned,
            ()-> ownerLeader().addEffect(new Effect(this,this, EffectTiming.BeginTurn,3,
                ()->ownerPlayer().draw(1)),false)
        )));
        setPlay(new Play(()-> ownerPlayer().getAreaFollowsAsGameObjBy(p->p.getJob().equals("吸血鬼")),
            true,
            target->{
                FollowCard followCard = (FollowCard) target;
                followCard.addKeyword("剧毒");
            }));
    }

}
