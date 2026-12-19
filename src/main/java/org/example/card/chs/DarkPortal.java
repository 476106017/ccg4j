package org.example.card.chs;

import lombok.Getter;
import lombok.Setter;
import org.example.card.AmuletCard;
import org.example.card.Card;
import org.example.card.FollowCard;
import org.example.constant.CardRarity;
import org.example.constant.EffectTiming;
import org.example.game.Effect;
import org.example.system.util.Lists;

import java.util.List;

/** 黑暗之门（r/customhearthstone，原为地标，这里改成护符） */
@Getter
@Setter
public class DarkPortal extends AmuletCard {
    private CardRarity rarity = CardRarity.LEGENDARY;
    public Integer cost = 10;
    public String name = "黑暗之门";
    public String job = "中立";
    private List<String> race = Lists.ofStr();
    public String mark = """
        回合开始时：随机召唤总费用为10的【疾驰】随从
        """;
    public String subMark = "";

    public void init() {
        setCountDown(2);
        addEffects(new Effect(this, this, EffectTiming.BeginTurn, obj -> openPortal()));
    }

    void openPortal() {
        int budget = 10;
        List<Class<? extends Card>> pool = ChsUtil.followPool(f -> f.hasKeyword("疾驰") && f.getCost() >= 1);
        info.msg(getNameWithOwner() + "开启，大军涌出！");
        while (budget > 0 && ownerPlayer().getArea().size() < ownerPlayer().getAreaMax()) {
            final int left = budget;
            List<Class<? extends Card>> fit = pool.stream()
                .filter(c -> costOf(c) <= left).toList();
            if (fit.isEmpty()) break;
            Class<? extends Card> pick = Lists.randOf(fit);
            budget -= costOf(pick);
            ownerPlayer().summon((FollowCard) createCard(pick));
        }
    }

    private static int costOf(Class<? extends Card> c) {
        return org.example.system.Database.getPrototype(c).getCost();
    }
}
