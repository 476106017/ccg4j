package org.example.card.ccg.bishop.spell;

import org.example.card.CardInfo;

import lombok.Getter;
import lombok.Setter;
import org.example.card.SpellCard;
import org.example.constant.CardRarity;
import org.example.game.Play;
import org.example.system.util.Lists;

import java.util.List;

/**
 * 圣痕的发动
 * 1费法术
 * 为你的主战者恢复1点生命值，对随机1个敌方随从造成X点伤害
 * X = 本回合你的主战者恢复的次数
 */
@Getter
@Setter
@CardInfo(
    name = "圣痕的发动",
    job = "主教",
    rarity = CardRarity.BRONZE,
    cost = 1,
    mark = """
            为你的主战者恢复1点生命值
            对随机1个敌方随从造成X点伤害（X = 本回合你的主战者恢复的次数）
            """
)
public class HolyStigma extends SpellCard {


    @Override
    public void init() {
        setPlay(new Play(() -> {
            // 先回复1点
            ownerPlayer().heal(1);

            // 获取本回合回复次数（简化实现，使用计数器）
            int healCount = ownerPlayer().getCount("本回合回复次数");

            // 对随机敌方随从造成伤害
            if (!enemyPlayer().getAreaFollowsAsFollow().isEmpty() && healCount > 0) {
                var target = Lists.randOf(enemyPlayer().getAreaFollowsAsFollow());
                info.damageEffect(this, target, healCount);
            }
        }));
    }
}
