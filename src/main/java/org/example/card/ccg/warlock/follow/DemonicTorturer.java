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
    name = "恶魔折磨师",
    job = "术士",
    race = {"恶魔"},
    rarity = CardRarity.BRONZE,
    cost = 3,
    atk = 2,
    hp = 4,
    mark = """
        攻击时：对手受到疲劳伤害
        """
)
public class DemonicTorturer extends FollowCard {

    public void init() {
        setMaxHp(getHp());
        setPlay(new Play(()->{
            if(ownerPlayer().getDeck().isEmpty()){
                ownerPlayer().addDeck(ownerPlayer().getAbandon().stream().toList());
            }
        }));
    }
}
