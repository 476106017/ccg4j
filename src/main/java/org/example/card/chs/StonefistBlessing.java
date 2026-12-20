package org.example.card.chs;

import lombok.Getter;
import lombok.Setter;
import org.example.card.Card;
import org.example.card.CardInfo;
import org.example.card.FollowCard;
import org.example.card.SpellCard;
import org.example.constant.CardRarity;
import org.example.constant.EffectTiming;
import org.example.game.Effect;
import org.example.game.GameObj;
import org.example.game.Play;

import java.util.ArrayList;
import java.util.List;

/** 石拳祝福（r/customhearthstone） */
@Getter
@Setter
@CardInfo(
    name = "石拳祝福",
    job = "中立",
    rarity = CardRarity.SILVER,
    cost = 4,
    mark = """
        将1个友方随从的攻击力/生命值变为6/7
        腐蚀：改为使其获得+6/+7
        """,
    subMark = "{corrupt}"
)
public class StonefistBlessing extends SpellCard {

    /** 已腐蚀：在手牌中时打出过费用更高的牌 */
    private boolean corrupted = false;

    @Override
    public String getSubMark() {
        return corrupted ? "已腐蚀：使其获得+6/+7" : "";
    }

    public void init() {
        setPlay(new Play(() -> new ArrayList<>(ownerPlayer().getAreaFollowsAsGameObj()), true, target -> {
            if (!(target instanceof FollowCard f)) return;
            if (corrupted) {
                f.addStatus(6, 7);
            } else {
                f.setAtk(6);
                f.setMaxHp(7);
                f.setHp(7);
                info.msg(f.getNameWithOwner() + "的攻击力/生命值变为6/7");
            }
        }));
        // 腐蚀：在手牌中时，打出一张费用更高的牌后升级
        addEffects(new Effect(this, this, EffectTiming.Boost,
            card -> !corrupted && ((Card) card).getCost() > getCost(),
            card -> {
                corrupted = true;
                info.msg(getNameWithOwner() + "被腐蚀了：改为使随从获得+6/+7");
            }));
    }
}
