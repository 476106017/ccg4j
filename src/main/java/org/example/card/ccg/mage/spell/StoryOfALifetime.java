package org.example.card.ccg.mage.spell;

import lombok.Getter;
import lombok.Setter;
import org.example.card.Card;
import org.example.card.SpellCard;
import org.example.constant.CardRarity;
import org.example.game.Play;
import org.example.system.util.Lists;

import java.util.List;

@Getter
@Setter
public class StoryOfALifetime extends SpellCard {
    private CardRarity rarity = CardRarity.GOLD;
    public Integer cost = 2;
    public String name = "一世的探究";
    public String job = "法师";
    private List<String> race = Lists.ofStr("宴乐");
    public String mark = """
            舍弃1张手牌。抽取2张卡牌。
            如果当前回合数大于或等于5，则额外抽取2张卡牌。
            """;
    public String subMark = "";

    @Override
    public void init() {
        setPlay(new Play(
                () -> ownerPlayer().getHandAsGameObj().stream()
                        .filter(obj -> obj != this)
                        .toList(),
                true,
                target -> {
                    if (target instanceof Card card) {
                        ownerPlayer().abandon(card);
                        ownerPlayer().draw(2);
                        if (getInfo().getTurn() >= 10) { // Information: getTurn returns total turns (both players).
                                                         // Turn 5 for player 1 is turn 9 or 10.
                            // Actually SV condition is 15 cards draw. Let's check getTurn meaning.
                            // In this framework, turn seems to be incremented every player turn.
                        }
                        // Let's check GameInfo.getTurn()
                    }
                }));
    }
}
