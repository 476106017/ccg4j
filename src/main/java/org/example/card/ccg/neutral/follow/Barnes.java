package org.example.card.ccg.neutral.follow;

import lombok.Getter;
import lombok.Setter;
import org.example.card.CardInfo;
import org.example.card.AreaCard;
import org.example.card.Card;
import org.example.card.FollowCard;
import org.example.constant.EffectTiming;
import org.example.game.Effect;
import org.example.game.Play;
import org.example.game.PlayerInfo;
import org.example.system.util.Lists;

import java.util.List;

import static org.example.constant.CounterKey.ALL_COST;
import org.example.constant.CardRarity;

@Getter
@Setter
@CardInfo(
    name = "巴内斯",
    job = "中立",
    rarity = CardRarity.RAINBOW,
    cost = 5,
    atk = 3,
    hp = 4,
    mark = """
        战吼：随机挑选你牌库里的一个随从，召唤一个1/1的复制。
        """
)
public class Barnes extends FollowCard {

    public void init() {
        setMaxHp(getHp());
        setPlay(new Play(() -> {
            final List<Card> deckBy = ownerPlayer().getDeckBy(p -> p instanceof FollowCard);
            final Card follow = Lists.randOf(deckBy);
            if(follow != null) {
                final FollowCard copy = (FollowCard) follow.copyBy(ownerPlayer());
                copy.setAtk(1);
                copy.setHp(1);
                copy.setMaxHp(1);
                ownerPlayer().summon(copy);
            }
        }));
    }
}
