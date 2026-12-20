package org.example.card.anime.deathnote.equipment;

import lombok.Getter;
import lombok.Setter;
import org.example.card.CardInfo;
import org.example.card.AreaCard;
import org.example.card.Card;
import org.example.card.EquipmentCard;
import org.example.constant.EffectTiming;
import org.example.game.Effect;
import org.example.game.Play;

import java.util.List;
import org.example.constant.CardRarity;

@Getter
@Setter
@CardInfo(
    name = "死亡笔记",
    job = "死亡笔记",
    rarity = CardRarity.LEGENDARY,
    cost = 4,
    mark = """
        战吼：抉择：
        1. 什么都不做
        2. 支付我方主战者一半生命，曝光对手场上全部随从的真实名字
        回合结束时：如果装备对象未攻击，则破坏敌方所有实名随从，并使战场上的夜神月返回手牌
        """
)
public class DeathNote extends EquipmentCard {

    private int apposition = 3;
    // 数值写进父类字段（原来子类另声明 transient 同名字段，下发给客户端的是父类的 0，手牌里显示 +0）
    { setAddAtk(0); setAddHp(0); }

    public void init() {
        getKeywords().add("游魂");
        setPlay(new Play(
            ()->ownerPlayer().getAreaFollowsAsGameObj(),2,
            (choice,gameObjs) -> {
                if(choice==2){
                    ownerLeader().damaged(this,ownerPlayer().getHp()/2);
                    enemyPlayer().getAreaFollows().forEach(Card::exposeRealName);
                }
            }));
        addEffects((new Effect(this,this, EffectTiming.EndTurn, obj->{
            if(getTarget().getTurnAttack() < getTarget().getTurnAttackMax()){
                List<AreaCard> areaFollows = enemyPlayer().getAreaFollowsBy(Card::isRealName);
                int killNum = destroy(areaFollows);
                ownerPlayer().getAreaFollowsBy(followCard ->
                        followCard.getName().equals("夜神月"))
                    .forEach(areaCard -> {

                        areaCard.count(killNum);

                        areaCard.backToHand();
                    });
            }
        })));
    }
}
