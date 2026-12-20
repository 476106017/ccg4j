package org.example.card.ccg.festival.follow;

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
    name = "吵吵歌迷",
    job = "中立",
    race = {"机械"},
    rarity = CardRarity.BRONZE,
    cost = 1,
    atk = 1,
    hp = 2,
    mark = """
        战吼：选择1个敌方随从，当本随从存活时，该随从被缴械
        """
)
public class ccgm extends FollowCard {

    private FollowCard targetFollow;

    public void init() {
        setMaxHp(getHp());
        setPlay(new Play(
            ()->enemyPlayer().getAreaFollowsAsGameObj(), false,
            targets->{
                if(targets!=null){
                    final FollowCard followCard = (FollowCard) targets;
                    followCard.addKeyword("缴械");
                    targetFollow = followCard;
                }
            }));

        addEffects((new Effect(this,this, EffectTiming.WhenNoLongerAtArea, obj->{
            if(targetFollow!=null && targetFollow.atArea())targetFollow.removeKeyword("缴械");
        })));
    }

}
