package org.example.card.ccg.necromancer.follow;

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
    name = "绞肉机",
    job = "死灵术士",
    rarity = CardRarity.BRONZE,
    cost = 3,
    atk = 3,
    hp = 4,
    mark = """
        战吼：随机绞碎牌堆的1个随从，墓地+3
        """
)
public class MeatGrinder extends FollowCard {

    public void init() {
        setMaxHp(getHp());
        setPlay(new Play(()->{
            FollowCard deckRandomFollow = ownerPlayer().getDeckRandomFollow();
            if(deckRandomFollow==null) return;// 牌库没有随从时原来空指针
            deckRandomFollow.removeWhenNotAtArea();
            ownerPlayer().addGraveyard(deckRandomFollow);

            ownerPlayer().countToGraveyard(3);
        }));
    }
}
