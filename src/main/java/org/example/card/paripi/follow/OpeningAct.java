package org.example.card.paripi.follow;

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
    name = "开幕式表演者",
    job = "派对咖",
    rarity = CardRarity.SILVER,
    cost = 2,
    atk = 2,
    hp = 2,
    mark = """
        战吼：搜索1张费用等于当前PP数的卡牌
        """
)
public class OpeningAct extends FollowCard {

    public void init() {
        setMaxHp(getHp());
        setPlay(new Play(()->
            ownerPlayer().draw(card -> card.getCost().equals(ownerPlayer().getPpNum()))));
    }
}
