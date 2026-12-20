package org.example.card.ccg.mage.spell;

import lombok.Getter;
import lombok.Setter;
import org.example.card.Card;
import org.example.card.SpellCard;
import org.example.constant.CardRarity;
import org.example.constant.EffectTiming;
import org.example.game.Play;
import org.example.system.util.Lists;

import java.util.List;

import static org.example.constant.CounterKey.PLAY_NUM;

@Getter
@Setter
public class MysticWisdom extends SpellCard {
    private CardRarity rarity = CardRarity.BRONZE;
    public Integer cost = 1;
    public String name = "阴阳的秘法";
    public String job = "法师";
    private List<String> race = Lists.ofStr();
    public String mark = """
            使1张手牌中的卡牌发动1次“魔力增幅”。
            如果本回合已使用的卡牌数为2张以上（不包含本卡牌），则改为发动2次。
            """;
    public String subMark = "";

    public void init() {
        setPlay(new Play(
                () -> ownerPlayer().getHandAsGameObjBy(card -> card != this),
                true,
                target -> {
                    if (target instanceof Card targetCard) {
                        int times = ownerPlayer().getCount(PLAY_NUM) >= 2 ? 2 : 1;
                        for (int i = 0; i < times; i++) {
                            // 模拟法术牌触发的增幅
                            targetCard.useEffects(EffectTiming.Boost, this);
                        }
                    }
                }));
    }
}
