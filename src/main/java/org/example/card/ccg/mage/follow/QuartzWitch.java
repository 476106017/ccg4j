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
public class QuartzWitch extends FollowCard {
    private CardRarity rarity = CardRarity.SILVER;
    private String name = "石英魔女";
    private Integer cost = 5;
    private int atk = 2;
    private int hp = 3;
    private String job = "法师";
    private List<String> race = Lists.ofStr();
    private String mark = """
            魔力增幅：消费-1
            战吼：抽1张牌。如果已发动“魔力增幅”10次以上，则改为抽2张牌。
            激励：使手牌中全部可发动“魔力增幅”的卡牌发动1次“魔力增幅”。
            """;
    private String subMark = "";

    public void init() {
        setMaxHp(getHp());

        // 增幅效果（减费 + 计数）
        addEffects(new Effect(this, this, EffectTiming.Boost, obj -> obj instanceof SpellCard, obj -> {
            addCost(-1);
            count("BOOST");
        }));

        // 战吼
        setPlay(new Play(() -> {
            int drawNum = getCount("BOOST") >= 10 ? 2 : 1;
            ownerPlayer().draw(drawNum);
        }));

        // 激励：改为增幅手牌1次
        addEffects(new Effect(this, this, EffectTiming.WhenLeaderSkill, obj -> {
            ownerPlayer().getHand().forEach(c -> {
                if (c != this) {
                    c.useEffects(EffectTiming.Boost, this);
                }
            });
        }));
    }
}
