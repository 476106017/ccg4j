package org.example.card.ccg.neutral.follow;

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
    name = "宏愿哥布林法师",
    job = "中立",
    race = {"人类"},
    rarity = CardRarity.BRONZE,
    cost = 2,
    atk = 2,
    hp = 1,
    mark = """
        战吼：将手牌的1张随从牌洗入牌堆，搜索1张费用低于该牌的随从牌
        """
)
public class AmbitiousGoblinMage  extends FollowCard {

    public void init() {
        setMaxHp(getHp());
        setPlay(new Play(
            ()->ownerPlayer().getHandAsGameObjBy(card ->
                card instanceof FollowCard followCard && followCard!=this ),
            false,
            target->{
                if(target==null)return;
                ownerPlayer().backToDeck((FollowCard)target);
                ownerPlayer().draw(card -> card instanceof FollowCard followCard && followCard.getCost() < getCost());
            }));

    }
}
