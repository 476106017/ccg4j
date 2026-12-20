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
    name = "艾萨拉的刃豹",
    job = "猎人",
    race = {"野兽"},
    rarity = CardRarity.BRONZE,
    cost = 4,
    atk = 4,
    hp = 3,
    mark = """
        亡语：将1张沉没的刃豹放到牌堆底部
        """
)
public class AzsharanSaber extends FollowCard {

    public void init() {
        setMaxHp(getHp());
        getKeywords().add("突进");
        addEffects((new Effect(this,this, EffectTiming.DeathRattle, obj->{
            ownerPlayer().addDeckBottom(createCard(SunkenSaber.class));
        })));
    }

    @Getter
    @Setter
    @CardInfo(
        name = "沉没的刃豹",
        job = "猎人",
        race = {"野兽"},
        rarity = CardRarity.BRONZE,
        cost = 4,
        atk = 4,
        hp = 3,
        mark = """
            亡语：招募1只野兽
            """
    )
    public static class SunkenSaber extends FollowCard {

        public SunkenSaber(){
            setMaxHp(getHp());
            getKeywords().add("突进");
            addEffects((new Effect(this,this, EffectTiming.DeathRattle, obj->{
                ownerPlayer().hire(card -> card instanceof FollowCard && card.hasRace("野兽"));
            })));
        }
    }

    }
