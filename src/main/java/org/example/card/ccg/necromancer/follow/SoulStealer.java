package org.example.card.ccg.necromancer.follow;

import lombok.Getter;
import lombok.Setter;
import org.example.card.CardInfo;
import org.example.card.AreaCard;
import org.example.card.Card;
import org.example.card.FollowCard;
import org.example.game.GameObj;
import org.example.game.Play;
import org.example.system.util.Lists;

import java.util.ArrayList;
import java.util.List;
import org.example.constant.CardRarity;

@Getter
@Setter
@CardInfo(
    name = "窃魂者",
    job = "死灵术士",
    rarity = CardRarity.BRONZE,
    cost = 8,
    atk = 5,
    hp = 5,
    mark = """
        战吼：破坏所有随从，他们全部进入你的墓地
        """
)
public class SoulStealer extends FollowCard {

    public void init() {
        setMaxHp(getHp());
        setPlay(new Play(()->{
            List<AreaCard> enemyFollows = enemyPlayer().getAreaFollows();
            List<AreaCard> all = new ArrayList<>(enemyFollows);
            all.addAll(ownerPlayer().getAreaFollows());
            destroy(all);

            List<Card> enemyCards = enemyFollows.stream().map(areaCard -> (Card) areaCard).toList();
            enemyPlayer().getGraveyard().removeAll(enemyCards);
            enemyCards.forEach(GameObj::changeOwner);
            ownerPlayer().addGraveyard(enemyCards);

        }));
    }
}
