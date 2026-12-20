package org.example.card.ccg.mage.follow;

import lombok.Getter;
import lombok.Setter;
import org.example.card.FollowCard;
import org.example.card.SpellCard;
import org.example.constant.CardRarity;
import org.example.constant.EffectTiming;
import org.example.game.Effect;
import org.example.game.Play;
import org.example.system.util.Lists;

import java.util.List;

@Getter
@Setter
public class CrystalFencer extends FollowCard {
    private CardRarity rarity = CardRarity.SILVER;
    private String name = "水晶魔剑士";
    private Integer cost = 2; // Unlimited version typically uses the 2pp version
    private int atk = 2;
    private int hp = 2;
    private String job = "法师";
    private List<String> race = Lists.ofStr();
    private String mark = """
            战吼：使自己手牌中全部可发动“魔力增幅”的卡牌发动1次“魔力增幅”。
            激励：使自己手牌中全部可发动“魔力增幅”的卡牌发动1次“魔力增幅”。
            """;
    private String subMark = "";

    public void init() {
        setMaxHp(getHp());

        // 战吼：魔力增幅1次
        setPlay(new Play(() -> {
            boostHand();
        }));

        // 激励：魔力增幅1次
        addEffects(new Effect(this, this, EffectTiming.WhenLeaderSkill, obj -> {
            boostHand();
        }));
    }

    private void boostHand() {
        ownerPlayer().getHand().forEach(c -> {
            if (c != this) {
                // Use self as source of boost
                c.useEffects(EffectTiming.Boost, this);
            }
        });
    }
}
