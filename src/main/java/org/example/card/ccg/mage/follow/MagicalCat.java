package org.example.card.ccg.mage.follow;

import lombok.Getter;
import lombok.Setter;
import org.example.card.FollowCard;
import org.example.card.SpellCard;
import org.example.constant.CardRarity;
import org.example.constant.EffectTiming;
import org.example.game.Damage;
import org.example.game.Effect;
import org.example.game.GameObj;
import org.example.system.util.Lists;

import java.util.List;

@Getter
@Setter
public class MagicalCat extends FollowCard {
    private CardRarity rarity = CardRarity.BRONZE;
    private String name = "魔法猫";
    private Integer cost = 4;
    private int atk = 1;
    private int hp = 1;
    private String job = "法师";
    private List<String> race = Lists.ofStr();
    private String mark = """
            突进
            每当发动“魔力增幅”效果时：
            如果是奇数次（第1次、第3次...），使消费-1。
            如果是偶数次（第2次、第4次...），获得+1/+0效果。
            攻击时：抽取2张卡牌。
            """;
    private String subMark = "";

    public void init() {
        setMaxHp(getHp());
        getKeywords().add("突进");

        // 增幅效果
        addEffects(new Effect(this, this, EffectTiming.Boost, obj -> obj instanceof SpellCard, obj -> {
            count("BOOST");
            int c = getCount("BOOST");
            if (c % 2 != 0) {
                // Odd: Cost -1
                addCost(-1);
            } else {
                // Even: +1/+0
                setAtk(getAtk() + 1);
            }
        }));

        // 攻击时 EffectTiming.WhenAttack
        addEffects(new Effect(this, this, EffectTiming.WhenAttack, obj -> {
            ownerPlayer().draw(2);
        }));
    }
}
