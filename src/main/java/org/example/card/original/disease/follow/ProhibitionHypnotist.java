package org.example.card.original.disease.follow;

import lombok.Getter;
import lombok.Setter;
import org.example.card.CardInfo;
import org.example.card.FollowCard;
import org.example.constant.EffectTiming;
import org.example.game.Effect;
import org.example.system.util.Lists;

import java.util.List;
import org.example.constant.CardRarity;

@Getter
@Setter
@CardInfo(
    name = "禁术催眠师",
    job = "疾病",
    rarity = CardRarity.GOLD,
    cost = 3,
    atk = 1,
    hp = 1,
    mark = """
        对手使用卡牌后，结束回合
        """
)
public class ProhibitionHypnotist extends FollowCard {

    public void init() {
        setMaxHp(getHp());
        addEffects(new Effect(this,this, EffectTiming.AfterEnemyPlay, obj->{
            getInfo().endTurnOfCommand();
        }));
    }
}
