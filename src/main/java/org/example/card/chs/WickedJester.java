package org.example.card.chs;

import lombok.Getter;
import lombok.Setter;
import org.example.card.CardInfo;
import org.example.card.FollowCard;
import org.example.constant.CardRarity;
import org.example.game.Play;

/** 恶毒的丑角（r/customhearthstone） */
@Getter
@Setter
@CardInfo(
    name = "恶毒的丑角",
    job = "中立",
    rarity = CardRarity.BRONZE,
    cost = 3,
    atk = 3,
    hp = 2,
    mark = """
        战吼：为你的对手召唤一个3/2的叛徒
        """
)
public class WickedJester extends FollowCard {

    public void init() {
        setPlay(new Play(() -> {
            Traitor traitor = enemyLeader().createCard(Traitor.class);
            traitor.addHistory("", "由" + ownerPlayer().getName() + "的恶毒的丑角召唤");
            enemyPlayer().summon(traitor);
        }));
    }

    @Getter
    @Setter
    @CardInfo(
        name = "叛徒",
        job = "中立",
        rarity = CardRarity.BRONZE,
        cost = 3,
        atk = 3,
        hp = 2,
        mark = """
            被恶毒的丑角送给对手的随从
            """
    )
    public static class Traitor extends FollowCard {
        public void init() {
        }
    }
}
