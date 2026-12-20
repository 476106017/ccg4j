package org.example.card.ccg.neutral.amulet;

import lombok.Getter;
import lombok.Setter;
import org.example.card.CardInfo;
import org.example.card.AmuletCard;
import org.example.game.Aura;
import org.example.system.util.Lists;

import org.example.constant.CardRarity;

@Getter
@Setter
@CardInfo(
    name = "阿秋霸",
    job = "中立",
    rarity = CardRarity.BRONZE,
    cost = 3,
    mark = """
        场上全部随从具有【守护】
        """
)
public class TestOfStrength extends AmuletCard {

    public void init() {
        setCountDown(2);
        // 光环：在场期间双方场上全部随从（包括之后召唤的）具有【守护】
        addKeywordAura(Aura.Side.BOTH, f -> true, "守护");
    }
}
