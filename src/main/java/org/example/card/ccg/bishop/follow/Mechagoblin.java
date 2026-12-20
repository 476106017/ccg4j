package org.example.card.ccg.bishop.follow;

import org.example.card.CardInfo;

import lombok.Getter;
import lombok.Setter;
import org.example.card.FollowCard;
import org.example.card._derivant.RepairMode;
import org.example.constant.CardRarity;
import org.example.constant.EffectTiming;
import org.example.game.Effect;
import org.example.system.util.Lists;

import java.util.List;

@Getter
@Setter
@CardInfo(
    name = "机甲哥布林",
    job = "中立",
    race = {"机械"},
    rarity = CardRarity.BRONZE,
    cost = 2,
    atk = 2,
    hp = 2,
    mark = "谢幕曲：增加1张修复模式卡片到手牌中。"
)
public class Mechagoblin extends FollowCard {


    @Override
    public void init() {
        setMaxHp(getHp());
        addEffects(new Effect(this, this, EffectTiming.DeathRattle, card -> {
            ownerPlayer().addHand(createCard(RepairMode.class));
        }));
    }
}
