package org.example.card.ccg.rogue.spell;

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
    name = "逃跑路线",
    job = "潜行者",
    rarity = CardRarity.BRONZE,
    cost = 1,
    mark = """
        使1个友方随从获得【亡语：返回手牌】
        """
)
public class EscapePlan extends SpellCard {

    public void init() {
        setPlay(new Play(()->ownerPlayer().getAreaFollowsAsGameObj(),
            true,
            target->{
                FollowCard followCard = (FollowCard) target;
                followCard.backToHand();
            }));
    }
}
