package org.example.card.chs;

import lombok.Getter;
import lombok.Setter;
import org.example.card.CardInfo;
import org.example.card.FollowCard;
import org.example.constant.CardRarity;
import org.example.constant.CounterKey;
import org.example.game.Play;

/** 斯温·银月（r/customhearthstone） */
@Getter
@Setter
@CardInfo(
    name = "斯温·银月",
    job = "中立",
    rarity = CardRarity.LEGENDARY,
    cost = 4,
    atk = 4,
    hp = 5,
    mark = """
        扰魔、吸血
        战吼：如果你的牌库里没有相同的牌，则你的牌库永远不会有相同的牌（重复的牌加入牌库时，变成一张同费用的其他牌）
        """
)
public class SwainSilvermoon extends FollowCard {

    public void init() {
        getKeywords().add("扰魔");
        getKeywords().add("吸血");
        setPlay(new Play(() -> {
            if (ownerPlayer().getCount(CounterKey.NO_DUPLICATE_DECK) > 0) {
                info.msg(ownerPlayer().getName() + "已经立下银月誓约，效果不叠加");
                return;
            }
            if (!ownerPlayer().deckHasNoDuplicates()) {
                info.msg(ownerPlayer().getName() + "的牌库里有相同的牌，银月誓约没有生效");
                return;
            }
            ownerPlayer().count(CounterKey.NO_DUPLICATE_DECK, 1);
            info.msg(ownerPlayer().getName() + "立下银月誓约：牌库永远不会有相同的牌");
        }));
    }
}
