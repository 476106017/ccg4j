package org.example.card.paripi.follow;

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
    name = "打Call宅男",
    job = "派对咖",
    rarity = CardRarity.BRONZE,
    cost = 1,
    atk = 0,
    hp = 1,
    mark = """
        战吼：使1名随机友方随从+1/+0
        亡语：回到手牌
        """
)
public class CallingOtaku extends FollowCard {

    public void init() {
        setMaxHp(getHp());
        setPlay(new Play(()->{
            FollowCard followCard = (FollowCard)ownerPlayer().getAreaRandomFollow();
            if(followCard!=null) followCard.addStatus(1,0);// 场上没有随从时原来空指针
        }));
        addEffects((new Effect(this,this, EffectTiming.DeathRattle, obj->{
            removeWhenNotAtArea();
            ownerPlayer().addHand(this);
        })));
    }
}
