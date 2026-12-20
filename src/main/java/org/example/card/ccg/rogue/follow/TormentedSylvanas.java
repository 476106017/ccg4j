package org.example.card.ccg.rogue.follow;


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
public class TormentedSylvanas extends FollowCard {

   private CardRarity rarity = CardRarity.BRONZE;
    private String name = "饱受折磨的希尔瓦娜斯";
    private Integer cost = 8;
    private int atk = 3;
    private int hp = 6;
    private String job = "潜行者";
    private List<String> race = Lists.ofStr();
    private String mark = """
        回合开始时：从对手牌堆中偷取3张牌，如果可偷取的牌不足3张，则输掉游戏
        """;
    private String subMark = "";

    public void init() {
        setMaxHp(getHp());

        addEffects(new Effect(this,this, EffectTiming.BeginTurn,()->{
            if(enemyPlayer().getDeck().size()<3)
                info.gameset(enemyPlayer());

            ownerPlayer().steal(3);
        }));
    }
}
