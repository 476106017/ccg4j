package org.example.card.ccg.warrior.spell;

import lombok.Getter;
import lombok.Setter;
import org.example.card.CardInfo;
import org.example.card.FollowCard;
import org.example.card.SpellCard;
import org.example.constant.CardRarity;
import org.example.game.GameObj;
import org.example.game.Play;

import java.util.ArrayList;
import java.util.List;

/** 炉石传说同名火焰法术 */
@Getter
@Setter
@CardInfo(
    name = "熔火吐息",
    job = "战士",
    race = {"火焰"},
    rarity = CardRarity.BRONZE,
    cost = 4,
    mark = """
        对一个随从造成5点伤害
        如果你的手牌中有龙，主战者获得5点格挡
        """
)
public class MoltenBreath extends SpellCard {

    public void init() {
        setPlay(new Play(() -> info.getAreaFollowsAsGameObj(), true, target -> {
            boolean dragon = ownerPlayer().getHand().stream().anyMatch(c -> c.getRace().contains("龙"));
            info.damageEffect(this, target, 5);
            if (dragon) {
                ownerPlayer().count(org.example.constant.CounterKey.BLOCK, 5);
                info.msg(ownerPlayer().getName() + "手中有龙，获得5点格挡");
            }
        }));
    }
}
