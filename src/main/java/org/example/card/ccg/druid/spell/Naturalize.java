package org.example.card.ccg.druid.spell;

import lombok.Getter;
import lombok.Setter;
import org.example.card.CardInfo;
import org.example.card.FollowCard;
import org.example.card.SpellCard;
import org.example.game.Play;
import org.example.system.util.Lists;

import java.util.List;
import org.example.constant.CardRarity;

@Getter
@Setter
@CardInfo(
    name = "自然平衡",
    job = "德鲁伊",
    race = {"自然"},
    rarity = CardRarity.SILVER,
    cost = 1,
    mark = """
        消灭一个随从，你的对手抽两张牌。
        """
)
public class Naturalize extends SpellCard {

    public void init() {
        setPlay(new Play(()->info.getAreaFollowsAsGameObj(),true,
            target->{
                final FollowCard followCard = (FollowCard) target;
                destroy(followCard);
                enemyPlayer().draw(2);
        }));
    }

}
