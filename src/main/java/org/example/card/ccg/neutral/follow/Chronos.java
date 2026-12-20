package org.example.card.ccg.neutral.follow;

import lombok.Getter;
import lombok.Setter;
import org.example.card.CardInfo;
import org.example.card.FollowCard;
import org.example.constant.EffectTiming;
import org.example.game.Effect;
import org.example.game.Play;
import org.example.system.util.Lists;

import java.util.Comparator;
import java.util.List;
import org.example.constant.CardRarity;

@Getter
@Setter
@CardInfo(
    name = "克罗诺斯",
    job = "中立",
    race = {"神"},
    rarity = CardRarity.LEGENDARY,
    cost = 8,
    atk = 4,
    hp = 3,
    mark = """
        战吼：双方主战者获得唯一效果【回合结束时，抽X张牌（X是自己战场随从的最高攻击力）】
        """
)
public class Chronos extends FollowCard {

    public void init() {
        setMaxHp(getHp());
        getKeywords().add("突进");
        setPlay(new Play(()->{
            ownerLeader().addEffect(new Effect(this, ownerLeader(), EffectTiming.EndTurn, ()->
                ownerPlayer().getAreaFollowsAsFollow().stream()
                    .max(Comparator.comparing(FollowCard::getAtk))
                    .ifPresent(followCard -> ownerPlayer().draw(followCard.getAtk())))
                ,true);
            enemyLeader().addEffect(new Effect(this, enemyLeader(), EffectTiming.EndTurn, ()->
                enemyPlayer().getAreaFollowsAsFollow().stream()
                    .max(Comparator.comparing(FollowCard::getAtk))
                    .ifPresent(followCard -> enemyPlayer().draw(followCard.getAtk())))
                ,true);
        }));
    }
}
