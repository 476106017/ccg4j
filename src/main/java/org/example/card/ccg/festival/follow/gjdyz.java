package org.example.card.ccg.festival.follow;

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
    name = "歌剧独演者",
    job = "术士",
    race = {"恶魔"},
    rarity = CardRarity.BRONZE,
    cost = 5,
    atk = 4,
    hp = 6,
    mark = """
        战吼：如果你没有控制其他随从，对所有敌方随从造成3点伤害
        """
)
public class gjdyz extends FollowCard {

    public void init() {
        setMaxHp(getHp());
        setPlay(new Play(()->{
            if(ownerPlayer().getAreaFollowsBy(p->p!=this).isEmpty()){
                info.damageMulti(this,enemyPlayer().getAreaFollowsAsGameObj(),3);
            }
        }));
    }

}
