package org.example.card.ccg.festival.follow;


import org.example.game.Aura;
import lombok.Getter;
import lombok.Setter;
import org.example.card.CardInfo;
import org.example.card.FollowCard;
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
            target->{
                if(target instanceof FollowCard followCard){
                    targetFollow = followCard;
                }
            }));
        // 光环：本随从在场时，选中的那个敌方随从被缴械
        addKeywordAura(Aura.Side.ENEMY, f -> f == targetFollow, "缴械");
    }

}
