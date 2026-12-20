package org.example.card.ccg.neutral.follow;

import lombok.Getter;
import lombok.Setter;
import org.example.card.CardInfo;
import org.example.card.FollowCard;
import org.example.constant.EffectTiming;
import org.example.game.Effect;
import org.example.game.GameObj;
import org.example.game.Play;
import org.example.system.util.Lists;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import org.example.constant.CardRarity;

@Getter
@Setter
@CardInfo(
    name = "《世界》捷尔加内亚",
    job = "中立",
    race = {"神"},
    rarity = CardRarity.RAINBOW,
    cost = 5,
    atk = 5,
    hp = 5,
    mark = """
        瞬念召唤：第10回合开始时，获得+5/+5、突进、攻击时：主战者获得唯一效果【回合结束时，对双方主战者和所有随从造成4点伤害】
        ——
        战吼：回复主战者5点生命。如果回复前血量在15以下，则抽2张牌、破坏对手场上攻击力最高的1张牌。
        """,
    subMark = "当前是第{}回合"
)
public class Zelgenea extends FollowCard {

    public String getSubMark() {
        return subMark.replaceAll("\\{}",info.getTurn()+"");
    }

    public void init() {
        setMaxHp(getHp());
        setPlay(new Play(() -> {
            int oldHp = ownerPlayer().getHp();
            ownerPlayer().heal(5);
            if(oldHp<15){
                ownerPlayer().draw(2);
                enemyPlayer().getAreaFollowsAsFollow().stream()
                    .max(Comparator.comparing(FollowCard::getAtk))
                    .ifPresent(followCard -> followCard.destroyedBy(this));
            }
        }));
        addEffects((new Effect(this,this, EffectTiming.InvocationBegin,
            ()-> info.getTurn() == 10,
            ()->{
                addStatus(5,5);
                addKeyword("突进");
                addEffects((new Effect(this,this, EffectTiming.WhenAttack,damage -> {
                    ownerLeader().addEffect(new Effect(this, ownerLeader(), EffectTiming.EndTurn,()->{
                        List<GameObj> objs = new ArrayList<>();
                        objs.add(ownerLeader());
                        objs.add(enemyLeader());
                        objs.addAll(enemyPlayer().getAreaFollows());
                        objs.addAll(ownerPlayer().getAreaFollows());
                        info.damageMulti(ownerLeader(),objs,4);
                    } ),true);
                })));
            }
        )));
    }
}
