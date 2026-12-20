package org.example.card.ccg.sts.spell;

import lombok.Getter;
import lombok.Setter;
import org.example.card.CardInfo;
import org.example.card.SpellCard;
import org.example.game.Play;
import org.example.system.util.Lists;

import java.util.List;

import static org.example.constant.CounterKey.POISON;
import org.example.constant.CardRarity;

@Getter
@Setter
@CardInfo(
    name = "催化剂",
    job = "杀戮尖塔",
    rarity = CardRarity.BRONZE,
    cost = 2,
    mark = """
        将一名敌人的中毒层数翻倍（三倍）。
        """
)
public class Catalyst extends SpellCard {

    public void init() {
        setPlay(new Play(()->{
            final Integer count = enemyPlayer().getCount(POISON);
            enemyPlayer().count(POISON,isUpgrade()?2*count:count);
        }));
    }

}
