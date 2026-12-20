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
 * 宝石闪光
 * 1费法术
 * 从你的牌堆中随机将1张护符加入手牌
 * （简化版：移除结晶相关效果）
 */
@Getter
@Setter
@CardInfo(
    name = "宝石闪光",
    job = "主教",
    rarity = CardRarity.BRONZE,
    cost = 1,
    mark = """
            从你的牌堆中随机将1张护符加入手牌
            """
)
public class JewelShine extends SpellCard {


    @Override
    public void init() {
        setPlay(new Play(() -> {
            // 从牌堆中找到所有护符
            var amulets = ownerPlayer().getDeck().stream()
                    .filter(card -> "护符".equals(card.getType()))
                    .toList();

            if (!amulets.isEmpty()) {
                var selected = Lists.randOf(amulets);
                ownerPlayer().getDeck().remove(selected);
                ownerPlayer().addHand(selected);
                info.msg(ownerPlayer().getName() + "将" + selected.getName() + "加入手牌");
            }
        }));
    }
}
