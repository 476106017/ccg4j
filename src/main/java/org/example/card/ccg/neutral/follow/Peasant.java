package org.example.card.ccg.neutral.follow;

import lombok.Getter;
import lombok.Setter;
import org.example.card.CardInfo;
import org.example.card.FollowCard;
import org.example.constant.EffectTiming;
import org.example.game.Effect;
import org.example.system.util.Lists;

import java.util.List;
import org.example.constant.CardRarity;

@Getter
@Setter
@CardInfo(
    name = "农夫",
    job = "中立",
    rarity = CardRarity.BRONZE,
    cost = 1,
    atk = 2,
    hp = 1,
    mark = """
        回合开始时：抽1张牌
        """
)
public class Peasant extends FollowCard {

    public void init() {
        setMaxHp(getHp());
        addEffects(new Effect(this,this, EffectTiming.BeginTurn,
            ()->ownerPlayer().draw(1)));
    }
}
