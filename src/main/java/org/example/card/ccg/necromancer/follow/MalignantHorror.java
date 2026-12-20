package org.example.card.ccg.necromancer.follow;

import lombok.Getter;
import lombok.Setter;
import org.example.card.CardInfo;
import org.example.card.AreaCard;
import org.example.card.FollowCard;
import org.example.constant.EffectTiming;
import org.example.game.Effect;
import org.example.system.util.Lists;

import java.util.List;
import org.example.constant.CardRarity;

@Getter
@Setter
@CardInfo(
    name = "恶毒恐魔",
    job = "死灵术士",
    rarity = CardRarity.BRONZE,
    cost = 4,
    atk = 2,
    hp = 4,
    mark = """
        回合结束时：死灵术 4：召唤1个该随从的复制
        """
)
public class MalignantHorror extends FollowCard {

    public void init() {
        setMaxHp(getHp());
        getKeywords().add("复生");
        addEffects((new Effect(this,this,
            EffectTiming.EndTurn, obj -> {
            ownerPlayer().costGraveyardCountTo(4,()-> ownerPlayer().summon((AreaCard) copy()));
        })));
    }
}
