package org.example.card.ccg.mage.spell;

import lombok.Getter;
import lombok.Setter;
import org.example.card.Card;
import org.example.card.SpellCard;
import org.example.constant.CardRarity;
import org.example.constant.EffectTiming;
import org.example.game.GameObj;
import org.example.game.Play;
import org.example.system.util.Lists;

import java.util.List;
import java.util.function.Consumer;
import java.util.function.Supplier;

@Getter
@Setter
public class SpellOfYinAndYang extends SpellCard {
    private CardRarity rarity = CardRarity.SILVER;
    public Integer cost = 1;
    public String name = "阴阳秘法";
    public String job = "法师";
    private List<String> race = Lists.ofStr();
    public String mark = """
            选择1张手牌中的卡牌，使其发动1次“魔力增幅”。
            """;
    public String subMark = "";

    @Override
    public void init() {
        // Explicitly define types to help compiler
        Supplier<List<GameObj>> targetSupplier = () -> {
            return ownerPlayer().getHandAsGameObjBy(card -> {
                // Determine if card can be spellboosted
                return card != this && !card.getEffects(EffectTiming.Boost).isEmpty();
            });
        };

        Consumer<GameObj> effectConsumer = target -> {
            // target matches Play's consumer generic type GameObj
            target.useEffects(EffectTiming.Boost, this);
        };

        setPlay(new Play(targetSupplier, true, effectConsumer));
    }
}
