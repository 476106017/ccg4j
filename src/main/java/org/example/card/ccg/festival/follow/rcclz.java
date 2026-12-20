package org.example.card.ccg.festival.follow;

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
    name = "人潮冲浪者",
    job = "中立",
    race = {"鱼人"},
    rarity = CardRarity.BRONZE,
    cost = 1,
    atk = 1,
    hp = 1,
    mark = """
        亡语：使任意一个其他随从获得+1/+1和此亡语
        """
)
public class rcclz extends FollowCard {

    private transient Effect deathRattle;

    public void init() {
        setMaxHp(getHp());
        deathRattle = new Effect(this,this, EffectTiming.DeathRattle, obj->{
            FollowCard follow = (FollowCard)ownerPlayer().getAreaRandomFollow();
            if(follow!=null){
                follow.addStatus(1,1);
                follow.addEffects(deathRattle);
            }
        });
        addEffects(deathRattle);
    }

}
