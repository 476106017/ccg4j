package org.example.card.ccg.mage.spell;

import org.example.card.CardInfo;

import lombok.Getter;
import lombok.Setter;
import org.example.card.AreaCard;
import org.example.card.SpellCard;
import org.example.card._derivant.FallenAngel;
import org.example.constant.CardRarity;
import org.example.game.Play;
import org.example.system.util.Lists;

import java.util.List;

@Getter
@Setter
@CardInfo(
    name = "反转之翼",
    job = "法师",
    rarity = CardRarity.SILVER,
    cost = 1,
    mark = """
            将1个敌方的随从或护符变身为堕天使。
            如果该随从或护符的消费为3以下，则变身为1/1。
            如果为4以上，则变身为5/5。
            """
)
public class InvertWings extends SpellCard {

    public void init() {
        setPlay(new Play(
                () -> enemyPlayer().getAreaAsGameObj(),
                true,
                target -> {
                    if (target instanceof AreaCard oldCard) {
                        // 用对方主战者创建，变身后的堕天使归对方、绑定到对局（原来直接 new，变身时报“未绑定的原型”）
                        boolean big = oldCard.getCost() >= 4;
                        FallenAngel token = oldCard.ownerLeader().createCard(FallenAngel.class, big ? 5 : 1, big ? 5 : 1);
                        if (big) token.setCost(4);
                        getInfo().transform(oldCard, token);
                    }
                }));
    }
}
