package org.example.card.ccg.necromancer.spell;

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
    name = "灵魂转移",
    job = "死灵术士",
    rarity = CardRarity.BRONZE,
    cost = 1,
    mark = """
        破坏1个自己的随从
        抽2张牌
        """
)
public class SoulConversion extends SpellCard {

    public void init() {
        setPlay(new Play(()->ownerPlayer().getAreaFollowsAsGameObj(),
            true,
            obj->{
                destroy((FollowCard)obj);
                ownerPlayer().draw(2);
            }));
    }

}
