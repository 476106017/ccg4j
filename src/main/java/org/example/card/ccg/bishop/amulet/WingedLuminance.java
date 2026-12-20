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
    name = "有翼的光明",
    job = "主教",
    rarity = CardRarity.BRONZE,
    cost = 2,
    mark = "倒计时 2\n入场曲：如果自己的场上有其他的有翼的光明，则会破坏这个护符，并抽取1张卡片。\n谢幕曲：抽取1张卡片。"
)
public class WingedLuminance extends AmuletCard {

    @Override
    public void init() {
        this.countDown = 2;
        setPlay(new Play(() -> {
            boolean hasOther = ownerPlayer().getArea().stream()
                    .anyMatch(c -> c != this && c instanceof WingedLuminance);

            if (hasOther) {
                info.msg(getNameWithOwner() + "检测到其他有翼的光明！");
                this.death();
                ownerPlayer().draw(1);
            }
        }));

        addEffects(new Effect(this, this, EffectTiming.DeathRattle, card -> {
            ownerPlayer().draw(1);
        }));
    }
}
