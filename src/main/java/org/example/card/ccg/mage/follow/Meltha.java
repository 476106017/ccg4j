package org.example.card.ccg.mage.follow;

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
public class Meltha extends FollowCard {
    private CardRarity rarity = CardRarity.LEGENDARY;
    private String name = "万能的奇迹·梅尔缇娜";
    private Integer cost = 4;
    private int atk = 4;
    private int hp = 4;
    private String job = "法师";
    private List<String> race = Lists.ofStr();
    private String mark = """
            魔力增幅：消费-1
            战吼：如果已发动“魔力增幅”10次以上，则对所有敌方随从造成4点伤害。
            激励：抽取2张卡牌；如果已发动“魔力增幅”10次以上，则将1张“万能的奇迹·梅尔缇娜”加入手牌，并使其消费变为0。
            """;
    private String subMark = "";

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
