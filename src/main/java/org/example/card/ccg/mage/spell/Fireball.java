package org.example.card.ccg.mage.spell;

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
    name = "火球术",
    job = "法师",
    race = {"火焰"},
    rarity = CardRarity.BRONZE,
    cost = 4,
    mark = """
        造成6点伤害（任意随从或敌方主战者）
        """
)
public class Fireball extends SpellCard {

    public void init() {
        setPlay(new Play(() -> {
            List<GameObj> t = new ArrayList<>(info.getAreaFollowsAsGameObj());
            t.add(enemyLeader());
            return t;
        }, true, target -> info.damageEffect(this, target, 6)));
    }
}
