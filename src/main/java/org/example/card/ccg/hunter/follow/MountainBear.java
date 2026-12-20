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
    name = "山岭野熊",
    job = "猎人",
    race = {"野兽"},
    rarity = CardRarity.BRONZE,
    cost = 7,
    atk = 5,
    hp = 6,
    mark = """
        亡语：召唤2只山熊宝宝；
        """
)
public class MountainBear extends FollowCard {

    public void init() {
        setMaxHp(getHp());
        addEffects((new Effect(this,this, EffectTiming.DeathRattle, obj->{
            ownerPlayer().summon(List.of(createCard(MountainCub.class),createCard(MountainCub.class)));
        })));
    }

    @Getter
    @Setter
    @CardInfo(name = "山熊宝宝", job = "猎人", race = {"野兽"}, rarity = CardRarity.BRONZE, cost = 3, atk = 2, hp = 4)
    public static class MountainCub extends FollowCard {

        public void init() {
            setMaxHp(getHp());
            getKeywords().add("守护");
        }
    }
}
