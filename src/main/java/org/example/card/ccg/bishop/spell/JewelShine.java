package org.example.card.ccg.bishop.spell;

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
public class JewelShine extends SpellCard {

    private CardRarity rarity = CardRarity.BRONZE;
    private Integer cost = 1;
    private String name = "宝石闪光";
    private String job = "主教";
    private List<String> race = Lists.ofStr();
    private String mark = """
            从你的牌堆中随机将1张护符加入手牌
            """;
    private String subMark = "";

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
