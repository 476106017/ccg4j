package org.example.card.original.disease.spell;

import lombok.Getter;
import lombok.Setter;
import org.example.card.CardInfo;
import org.example.card.SpellCard;
import org.example.game.Play;
import org.example.system.util.Lists;

import java.util.List;
import java.util.concurrent.TimeUnit;
import org.example.constant.CardRarity;

@Getter
@Setter
@CardInfo(
    name = "追逐噩梦",
    job = "疾病",
    rarity = CardRarity.SILVER,
    cost = 2,
    mark = """
        如果是对方回合，且回合剩余时间在2分钟内，则对敌方主战者造成10点伤害
        """
)
public class ChasingNightmare extends SpellCard {

    public void init() {
        getKeywords().add("速攻");
        setPlay(new Play(()->{
            if(info.thisPlayer() == enemyPlayer() && info.getRope().getDelay(TimeUnit.SECONDS)>120){
                info.damageEffect(this,enemyLeader(),10);
            }
        }));
    }

}
