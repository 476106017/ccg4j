package org.example.card.ccg.festival.spell;

import lombok.Getter;
import lombok.Setter;
import org.example.card.CardInfo;
import org.example.card.FollowCard;
import org.example.card.SpellCard;
import org.example.constant.EffectTiming;
import org.example.game.Effect;
import org.example.game.GameObj;
import org.example.game.Play;
import org.example.system.util.Lists;

import java.util.ArrayList;
import java.util.List;
import org.example.constant.CardRarity;

@Getter
@Setter
@CardInfo(
    name = "跳吧，虫子！",
    job = "萨满",
    race = {"火焰"},
    rarity = CardRarity.GOLD,
    cost = 5,
    mark = """
        使一个随从变成炎魔之王，下回合开始时PP-2
        """
)
public class tbcz extends SpellCard {

    public void init() {
        setPlay(new Play(
            ()->{
                // 创建一个新的可变列表，避免UnsupportedOperationException
                List<GameObj> _return = new ArrayList<>(enemyPlayer().getAreaFollowsAsGameObj());
                _return.addAll(ownerPlayer().getAreaFollowsAsGameObj());
                return _return;
            },true,
            obj -> {
                if(obj instanceof FollowCard followCard){
                    if(followCard.getOwner() == getOwner()){
                        getInfo().transform(followCard,createCard(ymzw.class));
                    }else {
                        getInfo().transform(followCard,createEnemyCard(ymzw.class));
                    }

                    ownerLeader().addEffect(new Effect(this,ownerLeader(), EffectTiming.BeginTurn,3,()->{
                        int ppNum = ownerPlayer().getPpNum();
                        ownerPlayer().setPpNum(Math.max(ppNum-2,0));
                    }), false);
                }
            }));
    }

    @Getter
    @Setter
    @CardInfo(
        name = "炎魔之王拉格纳罗斯",
        job = "中立",
        race = {"火焰"},
        rarity = CardRarity.SILVER,
        cost = 8,
        atk = 8,
        hp = 8,
        mark = """
            回合结束时：随机对一个敌人造成8点伤害
            """
    )
    public static class ymzw extends FollowCard {

        public void init() {
            setMaxHp(getHp());
            getKeywords().add("缴械");
            addEffects((new Effect(this,this, EffectTiming.EndTurn, obj->{
                List<GameObj> list = new ArrayList<>();
                list.add(enemyLeader());
                list.addAll(enemyPlayer().getAreaFollows());
                info.damageEffect(this,Lists.randOf(list),8);
            })));
        }
    }
}
