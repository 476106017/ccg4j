package org.example.card.dota.spell;

import lombok.Getter;
import lombok.Setter;
import org.example.card.CardInfo;
import org.example.card.AreaCard;
import org.example.card.FollowCard;
import org.example.card.SpellCard;
import org.example.constant.EffectTiming;
import org.example.game.Effect;
import org.example.game.Leader;
import org.example.game.Play;
import org.example.system.util.Lists;

import java.util.ArrayList;
import java.util.List;
import org.example.constant.CardRarity;

@Getter
@Setter
@CardInfo(
    name = "出兵的号角",
    job = "dota",
    rarity = CardRarity.SILVER,
    cost = 2,
    mark = """
        敌方回合结束时，双方各召唤3个近卫军团/天灾军团
        """
)
public class RoosterCrow extends SpellCard {

    public void init() {
        setPlay(new Play(
            () -> {
                Leader leader = ownerLeader();
                leader.addEffect(new Effect(this,leader,EffectTiming.EnemyEndTurn,3,()->{
                    // 对手的天灾军团必须由对手创建：原来用自己的 createCard，兵站在对手场上却归属自己，
                    // 引擎认为它“不在场”，影压等伤害全被跳过
                    Leader enemyLeader = enemyPlayer().getLeader();
                    List<AreaCard> cards = new ArrayList<>();
                    cards.add(enemyLeader.createCard(ScourgeCorps.class));
                    cards.add(enemyLeader.createCard(ScourgeCorps.class));
                    cards.add(enemyLeader.createCard(ScourgeCorps.class));
                    enemyPlayer().summon(cards);

                    cards = new ArrayList<>();
                    cards.add(createCard(SentinelCorps.class));
                    cards.add(createCard(SentinelCorps.class));
                    cards.add(createCard(SentinelCorps.class));
                    ownerPlayer().summon(cards);

                }),true);
            }));
    }
    @Getter
    @Setter
    @CardInfo(
        name = "近卫军团",
        job = "dota",
        race = {"精灵"},
        rarity = CardRarity.BRONZE,
        cost = 1,
        atk = 1,
        hp = 1,
        mark = """
        守护远古遗迹【生命之树】的忠实士兵
        """
    )
    public static class SentinelCorps extends FollowCard {

        public void init() {
            setMaxHp(getHp());
        }
    }

    @Getter
    @Setter
    @CardInfo(
        name = "天灾军团",
        job = "dota",
        race = {"不死"},
        rarity = CardRarity.BRONZE,
        cost = 1,
        atk = 1,
        hp = 1,
        mark = """
        守护远古遗迹【冰封王座】的忠实士兵
        """
    )
    public static class ScourgeCorps extends FollowCard {

        public void init() {
            setMaxHp(getHp());
        }
    }
}
