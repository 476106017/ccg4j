package org.example.card.chs;

import lombok.Getter;
import lombok.Setter;
import org.example.card.Card;
import org.example.card.CardInfo;
import org.example.card.FollowCard;
import org.example.constant.CardRarity;
import org.example.game.Play;

import java.util.List;

/** 时光窃贼姆诺兹多（r/customhearthstone） */
@Getter
@Setter
@CardInfo(
    name = "时光窃贼姆诺兹多",
    job = "中立",
    race = {"龙"},
    rarity = CardRarity.LEGENDARY,
    cost = 8,
    atk = 8,
    hp = 8,
    mark = """
        战吼：使用对手牌库顶的一张牌（归你所有，免费，随机目标）
        """
)
public class TimeThiefNozdormu extends FollowCard {

    public void init() {
        setPlay(new Play(() -> {
            List<Card> deck = enemyPlayer().getDeck();
            if (deck.isEmpty()) {
                info.msg(enemyPlayer().getName() + "的牌库已经空了，" + getNameWithOwner() + "什么也没偷到");
                return;
            }
            Card stolen = deck.removeFirst();
            // 直接改归属（数据驱动卡没法按类重新创建）
            stolen.setOwner(getOwner());
            stolen.setParent(ownerLeader());
            info.msg(getNameWithOwner() + "偷走了" + enemyPlayer().getName() + "牌库顶的" + stolen.getName() + "！");
            ChsUtil.playRandomly(stolen);
        }));
    }
}
