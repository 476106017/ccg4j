package org.example.card.ccg.mage.follow;

import org.example.card.CardInfo;

import lombok.Getter;
import lombok.Setter;
import org.example.card.FollowCard;
import org.example.card.SpellCard;
import org.example.constant.CardRarity;
import org.example.constant.EffectTiming;
import org.example.game.Damage;
import org.example.game.Effect;
import org.example.game.Play;
import org.example.system.util.Lists;

import java.util.List;

@Getter
@Setter
@CardInfo(
    name = "万能的奇迹·梅尔缇娜",
    job = "法师",
    rarity = CardRarity.LEGENDARY,
    cost = 4,
    atk = 4,
    hp = 4,
    mark = """
            魔力增幅：消费-1
            战吼：如果已发动“魔力增幅”10次以上，则对所有敌方随从造成4点伤害。
            激励：抽取2张卡牌；如果已发动“魔力增幅”10次以上，则将1张“万能的奇迹·梅尔缇娜”加入手牌，并使其消费变为0。
            """
)
public class Meltha extends FollowCard {

    public void init() {
        setMaxHp(getHp());

        // 增幅效果
        addEffects(new Effect(this, this, EffectTiming.Boost, obj -> obj instanceof SpellCard, obj -> {
            addCost(-1);
            count("BOOST");
        }));

        // 战吼
        setPlay(new Play(() -> {
            if (getCount("BOOST") >= 10) {
                enemyPlayer().getAreaFollowsAsGameObj().forEach(f -> {
                    new Damage(this, f, 4).apply();
                });
            }
        }));

        // 激励
        addEffects(new Effect(this, this, EffectTiming.WhenLeaderSkill, obj -> {
            ownerPlayer().draw(2);
            if (getCount("BOOST") >= 10) {
                FollowCard copy = createCard(Meltha.class);
                copy.setCost(0);
                ownerPlayer().addHand(copy);
            }
        }));
    }
}
