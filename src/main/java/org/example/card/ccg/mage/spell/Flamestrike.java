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
    name = "烈焰风暴",
    job = "法师",
    race = {"火焰"},
    rarity = CardRarity.SILVER,
    cost = 7,
    mark = """
        对所有敌方随从造成5点伤害
        """
)
public class Flamestrike extends SpellCard {

    public void init() {
        setPlay(new Play(() -> {
            List<GameObj> fs = new ArrayList<>(enemyPlayer().getAreaFollowsAsGameObj());
            fs.forEach(f -> info.damageEffect(this, f, 5));
        }));
    }
}
