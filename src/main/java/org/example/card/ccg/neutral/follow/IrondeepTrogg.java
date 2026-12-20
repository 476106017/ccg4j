package org.example.card.ccg.neutral.follow;

import lombok.Getter;
import lombok.Setter;
import org.example.card.CardInfo;
import org.example.card.FollowCard;
import org.example.card.SpellCard;
import org.example.constant.EffectTiming;
import org.example.game.Effect;
import org.example.system.util.Lists;

import java.util.List;
import org.example.constant.CardRarity;

@Getter
@Setter
@CardInfo(
    name = "深铁穴居人",
    job = "中立",
    rarity = CardRarity.BRONZE,
    cost = 1,
    atk = 1,
    hp = 2,
    mark = """
        敌方出牌时：如果打出的法术牌，则召唤另一个深铁穴居人
        """
)
public class IrondeepTrogg extends FollowCard {

    public void init() {
        setMaxHp(getHp());
        addEffects(new Effect(this,this, EffectTiming.WhenEnemyPlay,
            card->card instanceof SpellCard,
            card->ownerPlayer().summon(createCard(IrondeepTrogg.class))));
    }
}
