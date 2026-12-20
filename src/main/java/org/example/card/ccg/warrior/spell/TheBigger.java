package org.example.card.ccg.warrior.spell;

import lombok.Getter;
import lombok.Setter;
import org.example.card.CardInfo;
import org.example.card.SpellCard;
import org.example.game.Play;
import org.example.system.util.Lists;

import java.util.List;
import org.example.constant.CardRarity;

@Getter
@Setter
@CardInfo(
    name = "比大小",
    job = "战士",
    rarity = CardRarity.BRONZE,
    cost = 2,
    mark = """
        抽1张牌，如果你的牌堆张数多于对手牌堆，再抽1张
        """
)
public class TheBigger extends SpellCard {

    public void init() {
        setPlay(new Play(()->{
            ownerPlayer().draw(1);
            if(ownerPlayer().getDeck().size()>enemyPlayer().getDeck().size()){
                ownerPlayer().draw(1);
            }
        }));
    }

}
