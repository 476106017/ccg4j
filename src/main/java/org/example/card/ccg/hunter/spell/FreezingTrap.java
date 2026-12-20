package org.example.card.ccg.hunter.spell;

import lombok.Getter;
import lombok.Setter;
import org.example.card.CardInfo;
import org.example.card.FollowCard;
import org.example.card.SpellCard;
import org.example.constant.EffectTiming;
import org.example.game.Effect;
import org.example.game.Play;
import org.example.system.util.Lists;
import org.example.system.util.Msg;

import java.util.List;
import org.example.constant.CardRarity;

@Getter
@Setter
@CardInfo(
    name = "冰冻陷阱",
    job = "猎人",
    race = {"冰霜"},
    rarity = CardRarity.BRONZE,
    cost = 2,
    mark = """
        使一个未攻击的敌方随从移回拥有者手牌
        """
)
public class FreezingTrap extends SpellCard {

    public void init() {
        getKeywords().add("速攻");
        setPlay(new Play(
            ()-> enemyPlayer().getAreaFollowsAsGameObjBy(followCard -> followCard.getTurnAttack()==0), true,
            target->{
                FollowCard followCard = (FollowCard) target;
                if(followCard.getTurnAttack()==0){
                    followCard.backToHand();
                }else {
                    Msg.send(ownerPlayer().getSession(), "指定的随从已经攻击了，所以什么也没有发生");
                }
            }));
    }

    @Getter
    @Setter
    @CardInfo(name = "塔维什的山羊", job = "猎人", race = {"野兽"}, rarity = CardRarity.BRONZE, cost = 2, atk = 2, hp = 2)
    public static class TavishsRam extends FollowCard {

        public void init() {
            setMaxHp(getHp());
            getKeywords().add("远程");
        }
    }
}
