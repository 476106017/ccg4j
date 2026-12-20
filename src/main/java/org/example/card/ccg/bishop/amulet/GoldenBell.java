package org.example.card.ccg.bishop.amulet;

import org.example.card.CardInfo;

import lombok.Getter;
import lombok.Setter;
import org.example.card.AmuletCard;
import org.example.constant.CardRarity;
import org.example.constant.EffectTiming;
import org.example.game.Effect;
import org.example.game.Play;
import org.example.system.util.Lists;

import java.util.List;

@Getter
@Setter
@CardInfo(
    name = "黄金之钟",
    job = "主教",
    rarity = CardRarity.BRONZE,
    cost = 1,
    mark = "倒计时 3\n入场曲：回复自己的主战者1点生命值。\n谢幕曲：抽2张牌。"
)
public class GoldenBell extends AmuletCard {


    @Override
    public void init() {
        this.countDown = 3;
        setPlay(new Play(() -> {
            ownerPlayer().heal(1);
        }));
        addEffects(new Effect(this, this, EffectTiming.DeathRattle, card -> {
            ownerPlayer().draw(2);
        }));
    }
}
