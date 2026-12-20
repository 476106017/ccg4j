package org.example.card.ccg.bishop.follow;

import org.example.card.CardInfo;

import lombok.Getter;
import lombok.Setter;
import org.example.card.Card;
import org.example.card.FollowCard;
import org.example.constant.CardRarity;
import org.example.game.Play;
import org.example.system.util.Lists;

import java.util.List;

@Getter
@Setter
@CardInfo(
    name = "滑板佣兵",
    job = "中立",
    race = {"机械"},
    rarity = CardRarity.BRONZE,
    cost = 2,
    atk = 1,
    hp = 2,
    mark = "入场曲：随机将1张机械卡片由自己的牌堆抽取到手牌中。"
)
public class HoverboardMercenary extends FollowCard {


    @Override
    public void init() {
        setMaxHp(getHp());
        setPlay(new Play(() -> {
            List<Card> machinaCards = ownerPlayer().getDeck().stream()
                    .filter(c -> c.getRace().contains("机械"))
                    .toList();
            if (!machinaCards.isEmpty()) {
                Card drawn = Lists.randOf(machinaCards);
                ownerPlayer().getDeck().remove(drawn);
                ownerPlayer().addHand(drawn);
                info.msg(ownerPlayer().getName() + "抽到了" + drawn.getName());
            }
        }));
    }
}
