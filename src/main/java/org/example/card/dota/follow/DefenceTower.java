package org.example.card.dota.follow;

import lombok.Getter;
import lombok.Setter;
import org.example.card.CardInfo;
import org.example.card.AreaCard;
import org.example.card.FollowCard;
import org.example.constant.EffectTiming;
import org.example.game.Damage;
import org.example.game.Effect;
import org.example.system.util.Lists;

import java.util.List;
import org.example.constant.CardRarity;

@Getter
@Setter
@CardInfo(
    name = "防御塔",
    job = "dota",
    rarity = CardRarity.BRONZE,
    cost = 4,
    atk = 0,
    hp = 12,
    mark = """
        回合结束时，随机对敌方场上1个随从造成2点伤害
        """
)
public class DefenceTower extends FollowCard {

    public void init() {
        setMaxHp(getHp());
        getKeywords().add("缴械");
        addEffects((new Effect(this,this, EffectTiming.EndTurn, ()->{
            AreaCard areaRandomFollow = enemyPlayer().getAreaRandomFollow();
            if(areaRandomFollow!=null)
                new Damage(this,areaRandomFollow,2).apply();
        })));
    }
}
