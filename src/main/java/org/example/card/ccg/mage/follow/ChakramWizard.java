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
public class ChakramWizard extends FollowCard {
    private CardRarity rarity = CardRarity.SILVER;
    private String name = "查克拉巫师";
    private Integer cost = 2;
    private int atk = 2;
    private int hp = 2;
    private String job = "法师";
    private List<String> race = Lists.ofStr();
    private String mark = """
            战吼：如果已发动“魔力增幅”5次以上，则对1个敌方随从造成3点伤害。
            激励：使手牌中全部可发动“魔力增幅”的卡牌发动2次“魔力增幅”。
            """;
    private String subMark = "";

    public void init() {
        setMaxHp(getHp());

        // 增幅计数
        addEffects(new Effect(this, this, EffectTiming.Boost, obj -> obj instanceof SpellCard, obj -> count("BOOST")));

        // 战吼
        setPlay(new Play(
                () -> enemyPlayer().getAreaFollowsAsGameObjBy(f -> getCount("BOOST") >= 5),
                false,
                target -> {
                    if (target instanceof FollowCard && getCount("BOOST") >= 5) {
                        new Damage(this, target, 3).apply();
                    }
                }));

        // 激励：改为增幅手牌2次 (Standard Chakram Wizard play pattern)
        addEffects(new Effect(this, this, EffectTiming.WhenLeaderSkill, obj -> {
            ownerPlayer().getHand().forEach(c -> {
                if (c != this) {
                    c.useEffects(EffectTiming.Boost, this);
                    c.useEffects(EffectTiming.Boost, this);
                }
            });
        }));
    }
}
