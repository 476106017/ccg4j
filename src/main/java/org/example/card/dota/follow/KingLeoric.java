package org.example.card.dota.follow;

import lombok.Getter;
import lombok.Setter;
import org.example.card.CardInfo;
import org.example.card.FollowCard;
import org.example.card.SpellCard;
import org.example.constant.EffectTiming;
import org.example.game.Damage;
import org.example.game.Effect;
import org.example.game.Play;
import org.example.system.util.Lists;

import java.util.List;
import org.example.constant.CardRarity;

@Getter
@Setter
@CardInfo(
    name = "骷髅王",
    job = "dota",
    race = {"天灾军团", "英雄"},
    rarity = CardRarity.BRONZE,
    cost = 5,
    atk = 2,
    hp = 6,
    mark = """
        战吼：获得1张冥火暴击
        攻击时：15%几率造成3倍伤害的致命一击
        """
)
public class KingLeoric extends FollowCard {

    public void init() {
        setMaxHp(getHp());
        getKeywords().add("自愈");
        getKeywords().add("吸血");
        getKeywords().add("复生");
        setPlay(new Play(() -> ownerPlayer().addHand(createCard(StormBolt.class))));

        addEffects(new Effect(this,this,EffectTiming.WhenAttack,obj->{
            if(Math.random()>0.15)return;
            getInfo().msg("致命一击！");

            Damage damage = (Damage) obj;
            int damageInt = damage.getDamage();
            damage.setDamage(damageInt * 3);
        }));
    }

    @Getter
    @Setter
    @CardInfo(
        name = "冥火暴击",
        job = "dota",
        race = {"灵魂绑定", "火焰"},
        rarity = CardRarity.BRONZE,
        cost = 2,
        mark = """
        从剑尖向目标投掷一团来自地狱的火焰，造成2点伤害和2层【眩晕】
        """
    )
    public static class StormBolt extends SpellCard {

        public void init() {
            setPlay(new Play(()->enemyPlayer().getAreaFollowsAsGameObj(),true,obj->{
                if(obj instanceof FollowCard followCard){
                    new Damage(getParent(),followCard,2).apply();
                    followCard.addKeywordN("眩晕", 2);
                }
            }));
        }
    }

}
