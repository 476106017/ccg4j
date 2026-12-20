package org.example.card.chs;

import lombok.Getter;
import lombok.Setter;
import org.example.card.CardInfo;
import org.example.card.FollowCard;
import org.example.constant.CardRarity;
import org.example.game.Play;

/** 海床徘徊者（r/customhearthstone） */
@Getter
@Setter
@CardInfo(
    name = "海床徘徊者",
    job = "中立",
    rarity = CardRarity.SILVER,
    cost = 4,
    atk = 5,
    hp = 20,
    mark = """
        突进
        战吼：失去等同于你牌库卡牌数量的生命值，但生命值不会降到1点以下
        """
)
public class SeabedProwler extends FollowCard {

    public void init() {
        getKeywords().add("突进");
        setPlay(new Play(() -> {
            int lose = Math.min(ownerPlayer().getDeck().size(), getHp() - 1);
            if (lose <= 0) return;
            setHp(getHp() - lose);
            addHistory("", "失去" + lose + "点生命（牌库有" + ownerPlayer().getDeck().size() + "张牌）");
            info.msg(getNameWithOwner() + "失去了" + lose + "点生命（剩余" + getHp() + "点）");
        }));
    }
}
