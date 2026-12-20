package org.example.card.ccg.bishop.amulet;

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
public class GoldenBell extends AmuletCard {
    private CardRarity rarity = CardRarity.BRONZE;
    private String name = "黄金之钟";
    private Integer cost = 1;
    private String job = "主教";
    private List<String> race = Lists.ofStr();
    private String mark = "倒计时 3\n入场曲：回复自己的主战者1点生命值。\n谢幕曲：抽2张牌。";

    private String subMark = "";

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
