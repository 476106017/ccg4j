package org.example.card.anime.deathnote.follow;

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
    name = "夜神月",
    job = "死亡笔记",
    race = {"人类"},
    rarity = CardRarity.SILVER,
    cost = 2,
    atk = 2,
    hp = 1,
    mark = """
        亡语：对敌方主战者造成与【夜神月在场时死亡笔记击杀数量】等量的伤害
        """,
    subMark = "夜神月在场时死亡笔记击杀数量为{damage}"
)
public class YagamiLight  extends FollowCard {

    public String getSubMark() {
        return subMark.replaceAll("\\{damage}",getCount()+"");
    }

    public void init() {
        setMaxHp(getHp());
        addEffects((new Effect(this,this, EffectTiming.DeathRattle, obj->{
            enemyLeader().damaged(this,getCount());
        })));
    }
}
