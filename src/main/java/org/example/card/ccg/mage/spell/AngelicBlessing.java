package org.example.card.ccg.mage.spell;

import org.example.card.CardInfo;

import lombok.Getter;
import lombok.Setter;
import org.example.card.SpellCard;
import org.example.constant.CardRarity;
import org.example.game.Play;
import org.example.system.util.Lists;

import java.util.List;

@Getter
@Setter
@CardInfo(
    name = "天使的恩宠",
    job = "中立",
    rarity = CardRarity.GOLD,
    cost = 3,
    mark = """
            抽取2张卡牌。
            如果敌方主战者的生命值大于己方主战者的生命值，则回复自己的主战者2点生命值，并回复自己的能量2点。
            """
)
public class AngelicBlessing extends SpellCard {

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
