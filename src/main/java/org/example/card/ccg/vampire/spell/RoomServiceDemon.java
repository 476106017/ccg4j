package org.example.card.ccg.vampire.spell;

import lombok.Getter;
import lombok.Setter;
import org.example.card.CardInfo;
import org.example.card.AreaCard;
import org.example.card.Card;
import org.example.card.SpellCard;
import org.example.game.Play;
import org.example.system.util.Lists;

import java.util.List;
import org.example.constant.CardRarity;

@Getter
@Setter
@CardInfo(
    name = "客房服务的恶魔",
    job = "吸血鬼",
    race = {"宴乐"},
    rarity = CardRarity.BRONZE,
    cost = 1,
    mark = """
        舍弃1张自己的手牌。 随机给予1个敌方的从者4点伤害，并给予敌方的主战者2点伤害
        """
)
public class RoomServiceDemon extends SpellCard {

    public void init() {
        setPlay(new Play(
            ()->ownerPlayer().getHandAsGameObjBy(card ->card!=this ),
            true,
            target->{
                ownerPlayer().abandon((Card) target);
                final AreaCard areaRandomFollow = enemyPlayer().getAreaRandomFollow();
                if(areaRandomFollow!=null)info.damageEffect(this,areaRandomFollow,4);

                info.damageEffect(this,enemyLeader(),2);

            }));
    }

}
