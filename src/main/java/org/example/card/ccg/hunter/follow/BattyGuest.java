package org.example.card.ccg.hunter.follow;

import lombok.Getter;
import lombok.Setter;
import org.example.card.CardInfo;
import org.example.card.FollowCard;
import org.example.constant.EffectTiming;
import org.example.game.Effect;
import org.example.system.util.Lists;

import java.util.List;
import org.example.constant.CardRarity;

@Getter
@Setter
@CardInfo(
    name = "狂蝠来宾",
    job = "猎人",
    rarity = CardRarity.BRONZE,
    cost = 1,
    atk = 1,
    hp = 1,
    mark = """
        亡语：召唤1只2/1的蝙蝠
        """
)
public class BattyGuest extends FollowCard {

    public void init() {
        setMaxHp(getHp());
        addEffects((new Effect(this,this, EffectTiming.DeathRattle, obj->{
            ownerPlayer().summon(createCard(ThirstyBat.class));
        })));
    }

    @Getter
    @Setter
    @CardInfo(
        name = "饥渴的蝙蝠",
        job = "猎人",
        race = {"野兽"},
        rarity = CardRarity.BRONZE,
        cost = 1,
        atk = 2,
        hp = 1,
        mark = """
        """
    )
    public static class ThirstyBat extends FollowCard {

        public void init() {
            setMaxHp(getHp());
        }
    }
}
