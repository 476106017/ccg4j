package org.example.card.dota.follow;

import lombok.Getter;
import lombok.Setter;
import org.example.card.CardInfo;
import org.example.card.FollowCard;
import org.example.card.SpellCard;
import org.example.constant.EffectTiming;
import org.example.game.Damage;
import org.example.game.Effect;
import org.example.game.Leader;
import org.example.game.Play;
import org.example.system.util.Lists;

import java.util.List;
import org.example.constant.CardRarity;

@Getter
@Setter
@CardInfo(
    name = "鱼人夜行者",
    job = "dota",
    race = {"天灾军团", "英雄"},
    rarity = CardRarity.BRONZE,
    cost = 4,
    atk = 1,
    hp = 1,
    mark = """
        战吼：获得1张黑暗契约
        攻击时：如果攻击随从，则使其-1/-1并使自己+1/+1
        回合结束时：如果对方场上没有随从，则回满hp
        """
)
public class Slark extends FollowCard {

    public void init() {
        setMaxHp(getHp());
        getKeywords().add("突进");
        setPlay(new Play(() -> ownerPlayer().addHand(createCard(DarkPact.class))));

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
        name = "黑暗契约",
        job = "dota",
        race = {"灵魂绑定"},
        rarity = CardRarity.BRONZE,
        cost = 0,
        mark = """
        支付1hp，在下个回合开始时移除自身的负面关键字，然后再获得1张黑暗契约
        """
    )
    public static class DarkPact extends SpellCard {

        public void init() {
            setPlay(new Play(()->{
                // 黑暗契约的“父卡”必须是斯拉克。原来新的契约用 this.createCard 生成，父卡变成了上一张契约，
                // 第二次使用时强转 Slark 抛 ClassCastException（实测出现）
                if(!(getParent() instanceof Slark slark) || !slark.atArea()){
                    info.msg(getNameWithOwner() + "找不到在场的斯拉克，契约无效");
                    return;
                }
                new Damage(this, slark, slark.getHp()>1?1:0).apply();

                Leader leader = ownerLeader();
                leader.addEffect(new Effect(this,leader,EffectTiming.BeginTurn,3,()->{
                    slark.removeKeywordAll("眩晕");
                    slark.removeKeywordAll("缴械");
                    slark.removeKeywordAll("无法回复");
                    slark.removeKeywordAll("游魂");
                    ownerPlayer().addHand(slark.createCard(DarkPact.class));
                }),true);
            }));
        }
    }

}
