package org.example.card.ccg.neutral.follow;

import lombok.Getter;
import lombok.Setter;
import org.example.card.CardInfo;
import org.example.card.FollowCard;
import org.example.constant.EffectTiming;
import org.example.game.*;
import org.example.system.util.Lists;
import org.example.system.util.Maps;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.example.constant.CardRarity;

@Getter
@Setter
@CardInfo(
    name = "德纳修斯大帝",
    job = "中立",
    rarity = CardRarity.RAINBOW,
    cost = 10,
    atk = 10,
    hp = 10,
    mark = """
        战吼：对所有敌人造成总计5点伤害。无限注能（1）：伤害+1。
        """,
    subMark = "注能次数：{}"
)
public class SireDenathrius extends FollowCard {

    public String getSubMark() {
        return subMark.replaceAll("\\{}",getCount()+"");
    }

    public void init() {
        setMaxHp(getHp());
        getKeywords().add("吸血");
        addEffects((new Effect(this,this,
            EffectTiming.Charge, obj -> count())));
        setPlay(new Play(()->{
            int n = 5 + getCount();

            Map<GameObj,Integer> damageMap = new HashMap<>();
            damageMap.put(enemyLeader(),0);
            enemyPlayer().getAreaFollowsAsGameObj()
                .forEach(gameObj -> damageMap.put(gameObj,0));
            for (int i = 0; i < n; i++) {
                GameObj obj = Maps.randomKey(damageMap);
                if(obj instanceof FollowCard followCard && followCard.getHp()<=damageMap.get(obj)){
                    i--;continue;
                }
                damageMap.merge(obj, 1, Integer::sum);
            }

            List<Damage> damages = new ArrayList<>();
            damageMap.forEach((gameObj, integer) -> {
                damages.add(new Damage(this,gameObj,integer));
            });
            new DamageMulti(info,damages).apply();
        }));
    }
}
