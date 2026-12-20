package org.example.card.ccg.warlock.spell;

import org.example.card.CardInfo;
import org.example.card.HiddenCard;
import lombok.Getter;
import lombok.Setter;
import org.example.card.SpellCard;
import org.example.game.Play;
import org.example.system.util.Lists;

import java.util.List;
import org.example.constant.CardRarity;

@HiddenCard("摧毁自己的牌库")
@Getter
@Setter
@CardInfo(
    name = "除零错误",
    job = "术士",
    rarity = CardRarity.BRONZE,
    cost = 0,
    mark = """
        摧毁所有随从...以及你的牌库
        """
)
public class DivideByZero extends SpellCard {

    public void init() {
        setPlay(new Play(()->{
            destroy(info.getAreaFollowsCopy());
            info.exile(ownerPlayer().getDeckCopy());
        }));
    }

}
