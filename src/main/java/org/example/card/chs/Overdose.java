package org.example.card.chs;

import lombok.Getter;
import lombok.Setter;
import org.example.card.CardInfo;
import org.example.card.FollowCard;
import org.example.card.SpellCard;
import org.example.constant.CardRarity;
import org.example.game.GameObj;
import org.example.game.Play;

import java.util.List;

/** 过量用药（r/customhearthstone；原版也能指定自己的英雄，本游戏主战者 30 血打自己几乎必死，改为只能指定随从） */
@Getter
@Setter
@CardInfo(
    name = "过量用药",
    job = "中立",
    rarity = CardRarity.SILVER,
    cost = 1,
    mark = """
        为1个受伤的随从回复25点生命值
        过量治疗：目标死亡。死得很惨。
        """
)
public class Overdose extends SpellCard {

    public void init() {
        setPlay(new Play(() -> ChsUtil.allFollows(this).stream()
                .filter(o -> o instanceof FollowCard f && f.getHp() < f.getMaxHp())
                .toList(),
            true, target -> {
                if (!(target instanceof FollowCard f)) return;
                int over = f.heal(25);
                if (over > 0 && f.atArea()) {
                    info.msg(f.getNameWithOwner() + "过量治疗，死得很惨！");
                    destroy(f);
                }
            }));
    }
}
