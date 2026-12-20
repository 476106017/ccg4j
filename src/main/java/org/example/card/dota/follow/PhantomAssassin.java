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
    name = "幻影刺客",
    job = "dota",
    race = {"天灾军团", "英雄"},
    rarity = CardRarity.BRONZE,
    cost = 2,
    atk = 3,
    hp = 1,
    mark = """
        战吼：获得1张窒息之刃和1张幻影突袭
        攻击时：15%几率造成4.5倍伤害的致命一击
        有35%的几率闪避受到的普攻伤害(包含反击伤害)
        """
)
public class PhantomAssassin extends FollowCard {

    public void init() {
        setMaxHp(getHp());
        setPlay(new Play(() -> {
            ownerPlayer().addHand(createCard(StiflingDagger.class));
            ownerPlayer().addHand(createCard(PhantomStrike.class));
        }));

        addEffects(new Effect(this,this,EffectTiming.WhenAttack,obj->{
            if(Math.random()>0.15)return;
            getInfo().msg("恩赐解脱！");
            Damage damage = (Damage) obj;
            int damageInt = damage.getDamage();
            damage.setDamage((int)(damageInt * 4.5));
        }));
        addEffects(new Effect(this,this,EffectTiming.BeforeDamaged,obj->{
            if(Math.random()>0.35)return;

            getInfo().msg("丢失！");
            Damage damage = (Damage) obj;
            damage.setMiss(true);
        }));
    }

    @Getter
    @Setter
    @CardInfo(
        name = "窒息之刃",
        job = "dota",
        race = {"灵魂绑定"},
        rarity = CardRarity.BRONZE,
        cost = 1,
        mark = """
        投出匕首，对目标造成1点伤害和1层【眩晕】
        """
    )
    public static class StiflingDagger extends SpellCard {

        public void init() {
            setPlay(new Play(()->enemyPlayer().getAreaFollowsAsGameObj(),true,obj->{
                if(obj instanceof FollowCard followCard){
                    new Damage(getParent(),followCard,1).apply();
                    followCard.addKeyword("眩晕");
                }
            }));
        }
    }
    @Getter
    @Setter
    @CardInfo(
        name = "幻影突袭",
        job = "dota",
        race = {"灵魂绑定"},
        rarity = CardRarity.BRONZE,
        cost = 1,
        mark = """
        立即攻击1个敌方随从，之后重置普攻
        """
    )
    public static class PhantomStrike extends SpellCard {

        public void init() {
            setPlay(new Play(()->enemyPlayer().getAreaFollowsAsGameObj(),true,obj->{
                if(obj instanceof FollowCard followCard){
                    // 幻影刺客离场后（技能牌灵魂绑定仍在手里）不应再能“攻击”
                    if(!(getParent() instanceof FollowCard parent) || !parent.atArea()){
                        info.msg(getNameWithOwner() + "：幻影刺客不在场，技能无效");
                        return;
                    }
                    parent.attack(followCard);
                    parent.setTurnAttack(0);
                }
            }));
        }
    }

}
