package org.example.card.ccg.warlock.follow;

import lombok.Getter;
import lombok.Setter;
import org.example.card.CardInfo;
import org.example.card.FollowCard;
import org.example.constant.EffectTiming;
import org.example.game.Effect;
import org.example.game.Play;
import org.example.system.util.Lists;

import java.util.List;
import org.example.constant.CardRarity;

@Getter
@Setter
@CardInfo(
    name = "死亡侍女",
    job = "术士",
    race = {"恶魔"},
    rarity = CardRarity.BRONZE,
    cost = 3,
    atk = 5,
    hp = 3,
    mark = """
        战吼、亡语：我方主战者受到疲劳伤害
        """
)
public class MistressOfDeath extends FollowCard {

    public void init() {
        setMaxHp(getHp());
        setPlay(new Play(()-> ownerPlayer().wearyDamaged()));
        addEffects((new Effect(this,this, EffectTiming.DeathRattle,
            ()-> ownerPlayer().wearyDamaged())));

    }
}
