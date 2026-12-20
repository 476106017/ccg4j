package org.example.card.other.rule.amulet;


import org.example.game.Aura;
import lombok.Getter;
import lombok.Setter;
import org.example.card.CardInfo;
import org.example.card.AmuletCard;
import org.example.card.AreaCard;
import org.example.card.FollowCard;
import org.example.constant.EffectTiming;
import org.example.game.Effect;
import org.example.system.util.Lists;

import java.util.List;
import org.example.constant.CardRarity;

@Getter
@Setter
@CardInfo(
    name = "酒馆战棋",
    job = "游戏规则",
    race = {"机械"},
    rarity = CardRarity.BRONZE,
    cost = 3,
    mark = """
        若此卡在场上，双方全部随从获得【缴械】【疾驰】
        双方回合结束时，双方未攻击随从轮流发起攻击
        """
)
public class HearthstoneBattleChess  extends AmuletCard {

    public void init() {
        // 光环：在场期间双方场上全部随从（包括之后召唤的）具有【缴械】【疾驰】
        addKeywordAura(Aura.Side.BOTH, f -> true, "缴械");
        addKeywordAura(Aura.Side.BOTH, f -> true, "疾驰");

        addEffects((new Effect(this,this, EffectTiming.EndTurn, obj->autoBattle())));
        addEffects((new Effect(this,this, EffectTiming.EnemyEndTurn, obj->autoBattle())));
    }

    private void autoBattle() {
        while (true) {
            boolean end = true;
            // 获取还能攻击的随从（未达到攻击次数上限）
            List<FollowCard> thisFollows = info.thisPlayer().getAreaFollowsAsFollowBy(
                f -> f.getTurnAttack() < f.getTurnAttackMax()
            );
            if (!thisFollows.isEmpty()) {
                end = false;

                List<FollowCard> canAttackFollows = info.oppositePlayer().getAreaCanAttackFollows();
                if (!canAttackFollows.isEmpty())
                    thisFollows.get(0).attack(canAttackFollows.get(0));
                else
                    thisFollows.get(0).attack(info.oppositePlayer().getLeader());

            }

            // 获取还能攻击的随从（未达到攻击次数上限）
            List<FollowCard> thatFollows =  info.oppositePlayer().getAreaFollowsAsFollowBy(
                f -> f.getTurnAttack() < f.getTurnAttackMax()
            );
            if (!thatFollows.isEmpty()) {
                end = false;

                List<FollowCard> canAttackFollows =  info.thisPlayer().getAreaCanAttackFollows();
                if (!canAttackFollows.isEmpty())
                    thatFollows.get(0).attack(canAttackFollows.get(0));
                else
                    thatFollows.get(0).attack(info.thisPlayer().getLeader());
            }

            if (end) return;
        }
    }
}
