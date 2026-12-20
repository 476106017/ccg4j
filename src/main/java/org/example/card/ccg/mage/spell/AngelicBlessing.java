package org.example.card.ccg.mage.spell;

import lombok.Getter;
import lombok.Setter;
import org.example.card.SpellCard;
import org.example.constant.CardRarity;
import org.example.game.Play;
import org.example.system.util.Lists;

import java.util.List;

@Getter
@Setter
public class AngelicBlessing extends SpellCard {
    private CardRarity rarity = CardRarity.GOLD;
    public Integer cost = 3;
    public String name = "天使的恩宠";
    public String job = "中立";
    private List<String> race = Lists.ofStr();
    public String mark = """
            抽取2张卡牌。
            如果敌方主战者的生命值大于己方主战者的生命值，则回复自己的主战者2点生命值，并回复自己的能量2点。
            """;
    public String subMark = "";

    @Override
    public void init() {
        setPlay(new Play(() -> {
            ownerPlayer().draw(2);
            if (enemyPlayer().getHp() > ownerPlayer().getHp()) {
                ownerPlayer().heal(2);
                ownerPlayer().addPp(2);
            }
        }));
    }
}
