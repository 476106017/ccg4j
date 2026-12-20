package org.example.card.ccg.necromancer.follow;

import lombok.Getter;
import lombok.Setter;
import org.example.card.CardInfo;
import org.example.card.FollowCard;
import org.example.constant.EffectTiming;
import org.example.game.Effect;
import org.example.game.Play;
import org.example.system.util.Lists;

import java.util.List;
import org.example.constant.CardRarity;

@Getter
@Setter
@CardInfo(
    name = "妄想死神·米诺",
    job = "死灵术士",
    rarity = CardRarity.BRONZE,
    cost = 1,
    atk = 1,
    hp = 1,
    mark = """
        战吼：如果本场对战中发动亡语的卡牌数大于5，则获得+4/+4、突进
        亡语：墓地+1
        """,
    subMark = "本场对战发动亡语{}次"
)
public class MinoDaydreamingReaper extends FollowCard {

    @Override
    public String getSubMark() {
        int n = getInfo() == null ? 0 : ownerPlayer().getCount(EffectTiming.DeathRattle.getName());
        return subMark.replace("{}", String.valueOf(n));
    }

    public void init() {
        setMaxHp(getHp());
        setPlay(new Play(()->{
            if(ownerPlayer().getCount(EffectTiming.DeathRattle.getName()) > 5){
                addStatus(4,4);
                addKeyword("突进");
            }
        }));
        addEffects((new Effect(this,this,
            EffectTiming.DeathRattle, obj -> {
                ownerPlayer().countToGraveyard(1);
        })));
    }
}
