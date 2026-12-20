package org.example.card.chs;

import lombok.Getter;
import lombok.Setter;
import org.example.card.CardInfo;
import org.example.card.FollowCard;
import org.example.card.SpellCard;
import org.example.constant.CardRarity;
import org.example.game.Play;

import java.util.ArrayList;

/** 原始化（r/customhearthstone；原版的“临时”即本游戏的【虚无】，“冲锋”即【疾驰】） */
@Getter
@Setter
@CardInfo(
    name = "原始化",
    job = "中立",
    rarity = CardRarity.BRONZE,
    cost = 2,
    mark = """
        虚无
        沉默1个友方随从，然后使其获得【疾驰】
        """
)
public class Primalize extends SpellCard {

    public void init() {
        getKeywords().add("虚无");
        setPlay(new Play(() -> new ArrayList<>(ownerPlayer().getAreaFollowsAsGameObj()), true, target -> {
            if (!(target instanceof FollowCard f)) return;
            f.purify();
            f.addKeyword("疾驰");
        }));
    }
}
