package org.example.card.chs;

import lombok.Getter;
import lombok.Setter;
import org.example.card.CardInfo;
import org.example.card.FollowCard;
import org.example.constant.CardRarity;
import org.example.constant.CounterKey;
import org.example.game.Play;

/** 尤格，混乱之星（r/customhearthstone） */
@Getter
@Setter
@CardInfo(
    name = "尤格，混乱之星",
    job = "中立",
    race = {"古神"},
    rarity = CardRarity.GOLD,
    cost = 4,
    atk = 4,
    hp = 4,
    mark = """
        战吼：本局对战的剩余时间内，你的发现效果触发两次，但会随机选择选项
        """
)
public class YoggChaosStar extends FollowCard {

    public void init() {
        setPlay(new Play(() -> {
            if (ownerPlayer().getCount(CounterKey.CHAOS_DISCOVER) > 0) {
                info.msg(ownerPlayer().getName() + "已经受到混乱之星影响，效果不叠加");
                return;
            }
            ownerPlayer().count(CounterKey.CHAOS_DISCOVER, 1);
            info.msg(ownerPlayer().getName() + "陷入混乱：之后的发现效果触发两次，随机选择");
        }));
    }
}
