package org.example.card.ccg.rogue.spell;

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
    name = "讨价还价",
    job = "潜行者",
    rarity = CardRarity.BRONZE,
    cost = 1,
    mark = """
        手牌较少的玩家抽2张牌，另一位玩家增加5点生命上限并回复5点生命
        """
)
public class Haggle extends SpellCard {

    public void init() {
        setPlay(new Play(
            () -> {
                int size1 = ownerPlayer().getHand().size();
                int size2 = enemyPlayer().getHand().size();
                if(size1>=size2){
                    ownerPlayer().addHpMax(5);
                    ownerPlayer().heal(5);
                    enemyPlayer().draw(2);
                }else {
                    enemyPlayer().addHpMax(5);
                    enemyPlayer().heal(5);
                    ownerPlayer().draw(2);
                }
            }));
    }
}
