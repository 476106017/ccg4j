package org.example.card.ccg.mage.spell;

import org.example.card.CardInfo;
import org.example.card.HiddenCard;
import lombok.Getter;
import lombok.Setter;
import org.example.card.SpellCard;
import org.example.game.Play;
import org.example.system.util.Lists;

import java.util.List;
import org.example.constant.CardRarity;

@HiddenCard("超抽即输掉游戏")
@Getter
@Setter
@CardInfo(
    name = "绝望回溯",
    job = "法师",
    rarity = CardRarity.BRONZE,
    cost = 7,
    mark = """
        主战者回复40点生命
        使超抽效果变成：输掉游戏
        """
)
public class DesperateRewind extends SpellCard {

    public void init() {
        setPlay(new Play(()->{
            ownerPlayer().heal(40);
            ownerLeader().setOverDraw(integer -> getInfo().gameset(enemyPlayer()));
            ownerLeader().setOverDrawMark("输掉游戏");
        }));
    }

}
