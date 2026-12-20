package org.example.card.ccg.shaman.follow;

import lombok.Getter;
import lombok.Setter;
import org.example.card.CardInfo;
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
    name = "灵魂净化者",
    job = "萨满",
    rarity = CardRarity.BRONZE,
    cost = 2,
    atk = 2,
    hp = 1,
    mark = """
        战吼：将1个随从变身成其自身
        """
)
public class SpiritCleanser extends FollowCard {

    public void init() {
        setMaxHp(getHp());
        setPlay(new Play(
            ()->{
                List<GameObj> targets = new ArrayList<>();
                targets.addAll(enemyPlayer().getAreaFollowsAsGameObj());
                targets.addAll(ownerPlayer().getAreaFollowsAsGameObj());
                return targets;
            },
            false,
            targets->{
                FollowCard followCard = (FollowCard) targets;
                info.transform(followCard,followCard.createCard(followCard.getClass()));
            }));
    }
}
