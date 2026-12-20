package org.example.card.chs;

import lombok.Getter;
import lombok.Setter;
import org.example.card.CardInfo;
import org.example.card.SpellCard;
import org.example.constant.CardRarity;
import org.example.game.Play;
import org.example.game.PlayerInfo;
import org.example.system.util.Lists;

import java.util.List;

/** 病态生长（r/customhearthstone） */
@Getter
@Setter
@CardInfo(
    name = "病态生长",
    job = "中立",
    rarity = CardRarity.GOLD,
    cost = 1,
    mark = """
        抽3张牌，PP上限+3并回复3PP；
        之后你的3个回合中，无法抽牌，回合开始时PP上限也不会增长
        """
)
public class SickGrowth extends SpellCard {

    public void init() {
        setPlay(new Play(() -> {
            PlayerInfo p = ownerPlayer();
            p.draw(3);
            p.addPpMax(3);
            p.addPp(3);
            p.setNoDrawTurns(3);
            info.msg(p.getName() + "的病态生长开始反噬：接下来3个回合无法抽牌、PP上限不再增长");
        }));
    }
}
