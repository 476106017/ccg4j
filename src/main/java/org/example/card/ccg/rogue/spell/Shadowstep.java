package org.example.card.ccg.rogue.spell;

import lombok.Getter;
import lombok.Setter;
import org.example.card.CardInfo;
import org.example.card.AreaCard;
import org.example.card.SpellCard;
import org.example.game.Play;
import org.example.system.util.Lists;

import java.util.List;
import org.example.constant.CardRarity;

@Getter
@Setter
@CardInfo(
    name = "暗影步",
    job = "潜行者",
    rarity = CardRarity.BRONZE,
    cost = 0,
    mark = """
        返回1张我方随从，使其费用-2
        """
)
public class Shadowstep extends SpellCard {

    public void init() {
        setPlay(new Play(
            () -> ownerPlayer().getAreaFollowsAsGameObj(),true,
            gameObj -> {
                AreaCard areaCard = (AreaCard)gameObj;
                areaCard.backToHand();
                int newCost = areaCard.getCost()-2;
                areaCard.setCost(Math.max(newCost, 0));
            }));
    }
}
