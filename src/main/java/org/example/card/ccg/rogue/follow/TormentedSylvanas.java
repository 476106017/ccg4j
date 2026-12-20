package org.example.card.ccg.rogue.follow;

import org.example.card.CardInfo;
import org.example.card.HiddenCard;
import lombok.Getter;
import lombok.Setter;
import org.example.card.FollowCard;
import org.example.constant.EffectTiming;
import org.example.game.Effect;
import org.example.system.util.Lists;

import java.util.List;
import org.example.constant.CardRarity;

@HiddenCard("偷不到3张牌就输掉游戏")
@Getter
@Setter
@CardInfo(
    name = "饱受折磨的希尔瓦娜斯",
    job = "潜行者",
    rarity = CardRarity.BRONZE,
    cost = 8,
    atk = 3,
    hp = 6,
    mark = """
        回合开始时：从对手牌堆中偷取3张牌，如果可偷取的牌不足3张，则输掉游戏
        """
)
public class TormentedSylvanas extends FollowCard {

    public void init() {
        setMaxHp(getHp());

        addEffects(new Effect(this,this, EffectTiming.BeginTurn,()->{
            if(enemyPlayer().getDeck().size()<3)
                info.gameset(enemyPlayer());

            ownerPlayer().steal(3);
        }));
    }
}
