package org.example.card.ccg.bishop.follow;

import org.example.card.CardInfo;

import lombok.Getter;
import lombok.Setter;
import org.example.card.Card;
import org.example.card.FollowCard;
import org.example.card._derivant.RepairMode;
import org.example.constant.CardRarity;
import org.example.game.Play;
import org.example.system.util.Lists;

import java.util.List;
import java.util.Optional;

@Getter
@Setter
@CardInfo(
    name = "希望女王·莉迪耶尔",
    job = "主教",
    rarity = CardRarity.GOLD,
    cost = 3,
    atk = 2,
    hp = 3,
    mark = "入场曲：回复自己的主战者1点生命值。如果自己的手牌中有修复模式卡片，则会舍弃1张该卡片并抽取2张牌。"
)
public class Lyles extends FollowCard {


    @Override
    public void init() {
        setMaxHp(getHp());
        setPlay(new Play(() -> {
            ownerPlayer().heal(1);
            Optional<Card> repairMode = ownerPlayer().getHand().stream()
                    .filter(c -> c instanceof RepairMode)
                    .findFirst();
            if (repairMode.isPresent()) {
                ownerPlayer().abandon(repairMode.get());
                ownerPlayer().draw(2);
            }
        }));
    }
}
