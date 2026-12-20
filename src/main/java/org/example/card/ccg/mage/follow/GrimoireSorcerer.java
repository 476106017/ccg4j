package org.example.card.ccg.mage.follow;

import org.example.card.CardInfo;

import lombok.Getter;
import lombok.Setter;
import org.example.card.FollowCard;
import org.example.card.SpellCard;
import org.example.card.ccg.mage.spell.Insight;
import org.example.constant.CardRarity;
import org.example.constant.EffectTiming;
import org.example.game.Effect;
import org.example.game.Play;
import org.example.system.util.Lists;

import java.util.List;

@Getter
@Setter
@CardInfo(
    name = "魔导书巫师",
    job = "法师",
    rarity = CardRarity.BRONZE,
    cost = 6,
    atk = 3,
    hp = 3,
    mark = """
            魔力增幅：消费-1
            战吼：使手牌中可发动“魔力增幅”的卡牌发动1次“魔力增幅”，回复1点PP。
            激励：使手牌中可发动“魔力增幅”的卡牌发动1次“魔力增幅”，回复1点PP。
            """
)
public class GrimoireSorcerer extends FollowCard {

    public void init() {
        setMaxHp(getHp());

        // 增幅效果
        addEffects(new Effect(this, this, EffectTiming.Boost, obj -> obj instanceof SpellCard, obj -> {
            addCost(-1);
            count("BOOST");
        }));

        // 战吼
        setPlay(new Play(() -> {
            boostHand();
            ownerPlayer().addPp(1);
        }));

        // 激励
        addEffects(new Effect(this, this, EffectTiming.WhenLeaderSkill, obj -> {
            boostHand();
            ownerPlayer().addPp(1);
        }));
    }

    private void boostHand() {
        ownerPlayer().getHand().forEach(c -> {
            if (c != this) {
                c.useEffects(EffectTiming.Boost, new Insight());
            }
        });
    }
}
