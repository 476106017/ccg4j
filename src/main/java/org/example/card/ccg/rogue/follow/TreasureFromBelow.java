package org.example.card.ccg.rogue.follow;

import lombok.Getter;
import lombok.Setter;
import org.example.card.CardInfo;
import org.example.card.AmuletCard;
import org.example.card.AreaCard;
import org.example.card.Card;
import org.example.card.FollowCard;
import org.example.card._derivant.Derivant;
import org.example.constant.EffectTiming;
import org.example.game.Effect;
import org.example.system.util.Lists;

import java.util.List;
import java.util.function.Consumer;
import org.example.constant.CardRarity;

@Getter
@Setter
@CardInfo(
    name = "深海的秘藏",
    job = "潜行者",
    race = {"神龛"},
    rarity = CardRarity.LEGENDARY,
    cost = 0,
    atk = 0,
    hp = 2,
    mark = """
        瞬念召唤：回合开始时
        回合开始时：从你对手的牌库中偷取1张牌，其法力值消耗减少2点。
        """
)
public class TreasureFromBelow extends FollowCard {

    public void init() {
        setMaxHp(getHp());

        addEffects((new Effect(this,this, EffectTiming.InvocationBegin,
            ()->true,
            ()->ownerPlayer().steal(1).forEach(card -> card.addCost(-2))
        )));
        addEffects(new Effect(this,this, EffectTiming.BeginTurn,
            ()->ownerPlayer().steal(1).forEach(card -> card.addCost(-2))));

        addEffects((new Effect(this,this, EffectTiming.Leaving, obj->
            ownerPlayer().summon(createCard(TreasureLost.class))
        )));
    }

    @Getter
    @Setter
    @CardInfo(
        name = "深海的秘藏（复活中）",
        job = "复仇者",
        race = {"神龛"},
        rarity = CardRarity.LEGENDARY,
        cost = 0,
        mark = """
        复活中
        """
    )
    public static class TreasureLost extends AmuletCard {

        public void init() {
            setCountDown(2);

            addEffects((new Effect(this,this, EffectTiming.Leaving, obj-> {
                ownerPlayer().summon(createCard(TreasureFromBelow.class));
                ownerPlayer().steal(1).forEach(card -> card.addCost(-2));
            })));
        }
    }
}
