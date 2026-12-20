package org.example.card.ccg.neutral.spell;

import org.example.card.CardInfo;
import org.example.card.HiddenCard;
import lombok.Getter;
import lombok.Setter;
import org.example.card.SpellCard;
import org.example.constant.EffectTiming;
import org.example.game.Effect;
import org.example.game.Leader;
import org.example.game.Play;
import org.example.game.PlayerInfo;
import org.example.system.util.Lists;

import java.util.List;
import org.example.constant.CardRarity;

@HiddenCard("随从攻击就输掉游戏")
@Getter
@Setter
@CardInfo(
    name = "反战之战",
    job = "中立",
    race = {"任务"},
    rarity = CardRarity.GOLD,
    cost = 1,
    mark = """
        揭示：对战开始时，我方主战者获得【随从攻击时：输掉游戏】
        ——
        使超抽效果变成：赢得游戏胜利
        """
)
public class PacifistsWar extends SpellCard {

    public void init() {
        setPlay(new Play(()->{
            PlayerInfo player = ownerPlayer();
            player.getLeader().setOverDraw(i-> info.gameset(player));
            player.getLeader().setOverDrawMark("赢得游戏胜利");
        }));
        addEffects(new Effect(this,this, EffectTiming.InvocationBegin,
            ()->true,
            ()->{
                Leader leader = ownerLeader();
                leader.addEffect(new Effect(this,leader, EffectTiming.WhenAttack,damage->{
                    info.gameset(enemyPlayer());
                }), true);
            }));
    }

}
