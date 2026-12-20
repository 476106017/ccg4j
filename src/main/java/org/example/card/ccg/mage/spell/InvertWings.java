package org.example.card.ccg.mage.spell;

import lombok.Getter;
import lombok.Setter;
import org.example.card.AreaCard;
import org.example.card.SpellCard;
import org.example.card._derivant.FallenAngel;
import org.example.constant.CardRarity;
import org.example.game.Play;
import org.example.system.util.Lists;

import java.util.List;

@Getter
@Setter
public class InvertWings extends SpellCard {
    private CardRarity rarity = CardRarity.SILVER;
    public Integer cost = 1;
    public String name = "反转之翼";
    public String job = "法师";
    private List<String> race = Lists.ofStr();
    public String mark = """
            将1个敌方的随从或护符变身为堕天使。
            如果该随从或护符的消费为3以下，则变身为1/1。
            如果为4以上，则变身为5/5。
            """;
    public String subMark = "";

    public void init() {
        setPlay(new Play(
                () -> enemyPlayer().getAreaAsGameObj(),
                true,
                target -> {
                    if (target instanceof AreaCard oldCard) {
                        int costValue = oldCard.getCost();
                        FallenAngel token;
                        if (costValue >= 4) {
                            token = new FallenAngel(5, 5);
                        } else {
                            token = new FallenAngel(1, 1);
                        }
                        getInfo().transform(oldCard, token);
                    }
                }));
    }
}
