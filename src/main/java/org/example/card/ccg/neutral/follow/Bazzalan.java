package org.example.card.ccg.neutral.follow;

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
    name = "巴扎兰",
    job = "中立",
    rarity = CardRarity.BRONZE,
    cost = 4,
    atk = 2,
    hp = 3,
    mark = """
        战吼：你对手的手牌中每有1张法术牌，便抽1张牌。
        """
)
public class Bazzalan extends FollowCard {

    public void init() {
        setMaxHp(getHp());
        setPlay(new Play(()->{
            ownerPlayer().draw(enemyPlayer().getHandBy(p->p instanceof SpellCard).size());
        }));
    }
}
