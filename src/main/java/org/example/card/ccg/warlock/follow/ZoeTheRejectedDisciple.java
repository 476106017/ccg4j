package org.example.card.ccg.warlock.follow;

import lombok.Getter;
import lombok.Setter;
import org.example.card.CardInfo;
import org.example.card.FollowCard;
import org.example.game.Play;
import org.example.system.util.Lists;

import java.util.List;
import org.example.constant.CardRarity;

@Getter
@Setter
@CardInfo(
    name = "佐伊·被回绝的信徒",
    job = "术士",
    rarity = CardRarity.BRONZE,
    cost = 8,
    atk = 3,
    hp = 5,
    mark = """
        战吼：和你的对手交换疲劳伤害
        """
)
public class ZoeTheRejectedDisciple extends FollowCard {

    public void init() {
        setMaxHp(getHp());
        setPlay(new Play(()->{
            int weary = ownerPlayer().getWeary();
            ownerPlayer().setWeary(enemyPlayer().getWeary());
            enemyPlayer().setWeary(weary);
        }));

    }
}
