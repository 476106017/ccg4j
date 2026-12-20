package org.example.card.ccg.fairy.spell;

import lombok.Getter;
import lombok.Setter;
import org.example.card.CardInfo;
import org.example.card.AreaCard;
import org.example.card.SpellCard;
import org.example.game.GameObj;
import org.example.game.Play;
import org.example.system.util.Lists;

import java.util.List;
import org.example.constant.CardRarity;

@Getter
@Setter
@CardInfo(
    name = "对空射击",
    job = "妖精",
    rarity = CardRarity.SILVER,
    cost = 1,
    mark = """
        返回1张我方随从或我方护符，随机对敌方场上1名随从造成3点伤害
        """
)
public class AirboundBarrage extends SpellCard {

    public void init() {
        setPlay(new Play(
            () -> ownerPlayer().getAreaBy(areaCard -> true).stream()
                .map(areaCard -> (GameObj)areaCard).toList(),true,
            gameObjs -> {
                ((AreaCard) gameObjs).backToHand();
                info.damageEffect(this, Lists.randOf(enemyPlayer().getAreaFollowsAsFollow()),3);
            }));
    }
}
