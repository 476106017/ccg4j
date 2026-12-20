package org.example.card.chs;

import lombok.Getter;
import lombok.Setter;
import org.example.card.Card;
import org.example.card.CardInfo;
import org.example.card.FollowCard;
import org.example.constant.CardRarity;
import org.example.game.Play;

import java.util.List;

/** 贪婪的走私犯（r/customhearthstone，原版 1 费抽 7 张，按本游戏平衡改为 2 费抽 5 张） */
@Getter
@Setter
@CardInfo(
    name = "贪婪的走私犯",
    job = "中立",
    race = {"海盗"},
    rarity = CardRarity.SILVER,
    cost = 2,
    atk = 1,
    hp = 1,
    mark = """
        战吼：抽5张牌，使这些牌的费用翻倍
        """
)
public class GreedySmuggler extends FollowCard {

    public void init() {
        setPlay(new Play(() -> {
            List<Card> drawn = ownerPlayer().draw(5);
            // 手牌放不下而被除外的牌不用管
            List<Card> inHand = drawn.stream().filter(c -> ownerPlayer().getHand().contains(c)).toList();
            inHand.forEach(c -> c.setCost(c.getCost() * 2));
            if (!inHand.isEmpty()) {
                info.msg(getNameWithOwner() + "抽到的" + inHand.size() + "张牌费用翻倍了");
            }
        }));
    }
}
