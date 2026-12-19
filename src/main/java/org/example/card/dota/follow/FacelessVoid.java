package org.example.card.dota.follow;

import lombok.Getter;
import lombok.Setter;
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
public class FacelessVoid extends FollowCard {

   private CardRarity rarity = CardRarity.BRONZE;
    private String name = "虚空假面";
    private Integer cost = 2;
    private int atk = 2;
    private int hp = 2;
    private String job = "dota";
    private List<String> race = Lists.ofStr("天灾军团","英雄");
    private String mark = """
        战吼：获得1张时间结界
        攻击时：有25%的几率重置攻击，如果目标是随从还会给予目标1层【眩晕】
        """;
    private String subMark = "";


    public void init() {
        setMaxHp(getHp());
        getKeywords().add("突进");
        setPlay(new Play(() -> {
            ownerPlayer().addHand(createCard(Chronosphere.class));
        }));

        addEffects(new Effect(this,this,EffectTiming.WhenAttack,obj->{
            if(Math.random()>0.25)return;

            Damage damage = (Damage) obj;
            if(damage.getTo() instanceof FollowCard toFollow){
                toFollow.addKeyword("眩晕");
            }
            setTurnAttack(0);
        }));
    }

    @Getter
    @Setter
    public static class Chronosphere extends SpellCard {

        private CardRarity rarity = CardRarity.BRONZE;
        public Integer cost = 4;
        public String name = "时间结界";
        public String job = "dota";
        private List<String> race = Lists.ofStr("灵魂绑定");
        public String mark = """
        虚空假面获得【疾驰】并且每回合可以攻击2次
        """;
        public String subMark = "";

        public void init() {
            setPlay(new Play(()->{
                // 技能牌是灵魂绑定会一直留在手里，虚空假面离场后不应再生效
                if(!(getParent() instanceof FollowCard faceless) || !faceless.atArea()){
                    info.msg(getNameWithOwner() + "：虚空假面不在场，技能无效");
                    return;
                }
                faceless.addKeyword("疾驰");
                faceless.setTurnAttackMax(2);
            }));
        }
    }
}
