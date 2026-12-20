package org.example.card.ccg.hunter.follow;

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
    name = "海卓拉顿",
    job = "猎人",
    race = {"野兽"},
    rarity = CardRarity.BRONZE,
    cost = 7,
    atk = 5,
    hp = 5,
    mark = """
        战吼：召唤2个拥有【突进】的海卓拉顿之头
        """
)
public class Hydralodon extends FollowCard {

    public void init() {
        setMaxHp(getHp());
        setPlay(new Play(()-> {
            ownerPlayer().summon(List.of(
                createCard(HydralodonHead.class,"突进"),
                createCard(HydralodonHead.class,"突进")));
        }));
    }
    @Getter
    @Setter
    @CardInfo(
        name = "海卓拉顿之头",
        job = "猎人",
        race = {"野兽"},
        rarity = CardRarity.BRONZE,
        cost = 2,
        atk = 3,
        hp = 1,
        mark = """
            亡语：如果你控制着海卓拉顿，召唤2个海卓拉顿之头
            """
    )
    public static class HydralodonHead extends FollowCard {

        public void init() {
            setMaxHp(getHp());
            addEffects((new Effect(this,this, EffectTiming.DeathRattle, obj->{
                if(!ownerPlayer().getAreaBy(p->p instanceof Hydralodon).isEmpty()){
                    ownerPlayer().summon(List.of(
                        createCard(HydralodonHead.class),
                        createCard(HydralodonHead.class)));
                }
            })));
        }
    }

}
