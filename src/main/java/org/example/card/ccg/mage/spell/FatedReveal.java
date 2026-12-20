package org.example.card.ccg.mage.spell;

import lombok.Getter;
import lombok.Setter;
import org.example.card.Card;
import org.example.card.SpellCard;
import org.example.constant.CardRarity;
import org.example.constant.EffectTiming;
import org.example.game.Play;
import org.example.game.Effect;
import org.example.system.util.Lists;

import java.util.List;

@Getter
@Setter
public class FatedReveal extends SpellCard {
    private CardRarity rarity = CardRarity.SILVER;
    public Integer cost = 2;
    public String name = "一世的探究";
    public String job = "法师";
    private List<String> race = Lists.ofStr();
    public String mark = """
            舍弃1张手牌。抽取2张卡牌。
            魔力增幅 (5次以上)：将抽到的卡牌发动2次“魔力增幅”。
            """;
    public String subMark = "";

    public void init() {
        // 追踪增幅次数
        addEffects(new Effect(this, this, EffectTiming.Boost, obj -> true, obj -> count("BOOST")));

        setPlay(new Play(
                () -> ownerPlayer().getHandAsGameObjBy(card -> card != this),
                true,
                target -> {
                    if (target instanceof Card discardCard) {
                        ownerPlayer().abandon(discardCard);
                    }
                    List<Card> drawn = ownerPlayer().draw(2);
                    if (getCount("BOOST") >= 5) {
                        drawn.forEach(c -> {
                            c.useEffects(EffectTiming.Boost, this);
                            c.useEffects(EffectTiming.Boost, this);
                        });
                    }
                }));
    }
}
