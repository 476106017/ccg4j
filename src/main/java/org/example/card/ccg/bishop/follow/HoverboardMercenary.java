package org.example.card.ccg.bishop.follow;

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
public class HoverboardMercenary extends FollowCard {
    private CardRarity rarity = CardRarity.BRONZE;
    private String name = "滑板佣兵";
    private Integer cost = 2;
    private int atk = 1;
    private int hp = 2;
    private String job = "中立";
    private List<String> race = Lists.ofStr("机械");
    private String mark = "入场曲：随机将1张机械卡片由自己的牌堆抽取到手牌中。";

    private String subMark = "";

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
