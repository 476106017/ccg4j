package org.example.card.ccg.druid.spell;

import lombok.Getter;
import lombok.Setter;
import org.example.card.CardInfo;
import org.example.card.SpellCard;
import org.example.constant.EffectTiming;
import org.example.game.Effect;
import org.example.game.Play;
import org.example.system.util.Lists;

import java.util.List;
import org.example.constant.CardRarity;

@Getter
@Setter
@CardInfo(
    name = "生物计划",
    job = "德鲁伊",
    race = {"自然"},
    rarity = CardRarity.SILVER,
    cost = 1,
    mark = """
        每个玩家获得两个法力水晶。
        """
)
public class BiologyProject extends SpellCard {

    public void init() {
        setPlay(new Play(()->{
            ownerPlayer().addPpMax(2);
            ownerPlayer().addPp(2);
            enemyPlayer().addPpMax(2);
            enemyPlayer().addPp(2);
        }));
    }

}
