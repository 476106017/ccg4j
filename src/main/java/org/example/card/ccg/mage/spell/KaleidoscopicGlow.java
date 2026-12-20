package org.example.card.ccg.mage.spell;

import lombok.Getter;
import lombok.Setter;
import org.example.card.AreaCard;
import org.example.card.SpellCard;
import org.example.constant.CardRarity;
import org.example.game.Play;
import org.example.system.util.Lists;

import java.util.List;
import java.util.stream.Stream;

@Getter
@Setter
public class KaleidoscopicGlow extends SpellCard {
    private CardRarity rarity = CardRarity.BRONZE;
    public Integer cost = 2;
    public String name = "虹の辉き";
    public String job = "法师";
    private List<String> race = Lists.ofStr();
    public String mark = """
            将1个消费为2以下的随从或护符移回手牌。
            抽取1张卡牌。
            """;
    public String subMark = "";

    public void init() {
        setPlay(new Play(
                () -> Stream.concat(
                        ownerPlayer().getAreaAsGameObj().stream(),
                        enemyPlayer().getAreaAsGameObj().stream())
                        .filter(obj -> obj instanceof AreaCard areaCard && areaCard.getCost() <= 2)
                        .toList(),
                true,
                target -> {
                    if (target instanceof AreaCard areaCard) {
                        areaCard.backToHand();
                    }
                    ownerPlayer().draw(1);
                }));
    }
}
