package org.example.card.other.rule.spell;

import lombok.Getter;
import lombok.Setter;
import org.example.card.CardInfo;
import org.example.card.SpellCard;
import org.example.constant.EffectTiming;
import org.example.game.Effect;
import org.example.game.Play;
import org.example.system.util.Lists;

import java.util.List;
import org.example.constant.CardRarity;

@Getter
@Setter
@CardInfo(
    name = "+4",
    job = "游戏规则",
    rarity = CardRarity.BRONZE,
    cost = 4,
    mark = """
        对手获得1张质疑、抽4张牌、并在下个回合只能使用质疑
        （对手可以质疑你手牌有费用小于等于4的牌）
        """
)
public class UnoPlus4 extends SpellCard {

    public int target = 2;

    public void init() {
        setPlay(new Play(()->{
            enemyPlayer().addHand(createEnemyCard(UnoDoubt.class));
            enemyPlayer().draw(4);
            enemyPlayer().setHandPlayable(card -> card instanceof UnoDoubt);
        }));
    }

    @Getter
    @Setter
    @CardInfo(
        name = "质疑",
        job = "游戏规则",
        rarity = CardRarity.BRONZE,
        cost = 0,
        mark = """
        在手牌上回合结束时：舍弃此卡
        ——
        质疑对手手牌有费用小于等于4的牌：
        若成功，自己可以使用卡牌，对手抽4张牌、并在下个回合无法使用卡牌；
        若失败，再抽2张牌；
        """
    )
    public static class UnoDoubt extends SpellCard {

        public int target = 2;

        public void init() {
            addEffects(new Effect(this,this, EffectTiming.EndTurnAtHand,
                ()-> enemyPlayer().abandon(this)));
            setPlay(new Play(()->{
                boolean succ = ownerPlayer().getHandBy(card -> card.getCost() <= 4).size() > 0;
                if(succ){
                    info.msg("质疑成功！可以使用卡牌；对手抽4张牌、并在下个回合无法使用卡牌");
                    enemyPlayer().setHandPlayable(card -> true);
                    ownerPlayer().draw(4);
                    ownerPlayer().setHandPlayable(card -> false);
                }else {
                    info.msg("质疑失败！再抽2张牌");
                    enemyPlayer().draw(2);
                }
            }));
        }

    }

}
