package org.example.card.ccg.mage.spell;

import org.example.card.CardInfo;

import lombok.Getter;
import lombok.Setter;
import org.example.card.AreaCard;
import org.example.card.SpellCard;
import org.example.constant.CardRarity;
import org.example.game.Play;
import org.example.system.util.Lists;

import java.util.List;
import java.util.stream.Stream;

@Getter
@Setter
@CardInfo(
    name = "虹の辉き",
    job = "法师",
    rarity = CardRarity.BRONZE,
    cost = 2,
    mark = """
            将1个消费为2以下的随从或护符移回手牌。
            抽取1张卡牌。
            """
)
public class KaleidoscopicGlow extends SpellCard {

    public void init() {
        setPlay(new Play(
                () -> Stream.concat(
                        ownerPlayer().getAreaAsGameObj().stream(),
                        enemyPlayer().getAreaAsGameObj().stream())
                        .filter(obj -> obj instanceof AreaCard areaCard && areaCard.getCost() <= 2)
                        .toList(),
                true,
                target -> {
                    if (target instanceof AreaCard areaCard) {
                        areaCard.backToHand();
                    }
                    ownerPlayer().draw(1);
                }));
    }
}
