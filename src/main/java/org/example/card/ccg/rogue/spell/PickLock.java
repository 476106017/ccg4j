package org.example.card.ccg.rogue.spell;

import lombok.Getter;
import lombok.Setter;
import org.example.card.CardInfo;
import org.example.card.FollowCard;
import org.example.card.SpellCard;
import org.example.constant.EffectTiming;
import org.example.game.Effect;
import org.example.game.Play;
import org.example.system.util.Lists;

import java.util.List;
import org.example.constant.CardRarity;

@Getter
@Setter
@CardInfo(
    name = "开锁",
    job = "潜行者",
    rarity = CardRarity.BRONZE,
    cost = 3,
    mark = """
        对敌方场上一名随从造成2点伤害
        超杀：除外该随从并抽1张牌
        """
)
public class PickLock extends SpellCard {

    public void init() {
        setPlay(new Play(
            () -> enemyPlayer().getAreaFollowsAsGameObj(),true,
            gameObjs -> {
                info.damageEffect(this, gameObjs,2);
            }));
        addEffects((new Effect(this,this, EffectTiming.WhenKill,
            obj -> ((FollowCard) obj).getHp() < 0,
            obj -> {
                info.exile(((FollowCard) obj));
                ownerPlayer().draw(1);
            })));
    }
}
