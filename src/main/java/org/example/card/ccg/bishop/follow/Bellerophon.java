package org.example.card.ccg.bishop.follow;

import lombok.Getter;
import lombok.Setter;
import org.example.card.FollowCard;
import org.example.constant.CardRarity;
import org.example.constant.EffectTiming;
import org.example.game.Damage;
import org.example.game.Effect;
import org.example.system.util.Lists;

import java.util.List;

@Getter
@Setter
public class Bellerophon extends FollowCard {
    private CardRarity rarity = CardRarity.GOLD;
    private String name = "贝勒罗丰";
    private Integer cost = 3;
    private int atk = 2;
    private int hp = 3;
    private String job = "主教";
    private List<String> race = Lists.ofStr();
    private String mark = "激励：给予自己的主战者「每当自己的主战者回复生命值时，对敌方所有随从造成1点伤害」的效果。";
    private String subMark = "";

    @Override
    public void init() {
        setMaxHp(getHp());
        addEffects(new Effect(this, this, EffectTiming.WhenLeaderSkill, card -> {
             ownerLeader().addEffect(new Effect(
                    this,
                    ownerLeader(),
                    EffectTiming.LeaderHealed,
                    -1,
                    c -> {
                        info.msg(getName() + "的主战者效果发动！");
                        ownerPlayer().getEnemy().getAreaFollowsAsGameObj().forEach(enemy -> {
                            new Damage(this, enemy, 1).apply();
                        });
                    }));
        }));
    }
}