package org.example.card.ccg.festival.follow;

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
    name = "吵吵演艺团",
    job = "圣骑士",
    race = {"机械"},
    rarity = CardRarity.BRONZE,
    cost = 9,
    atk = 3,
    hp = 6,
    mark = """
        亡语：召唤3个吵吵机器人
        """
)
public class ccyyt extends FollowCard {

    public void init() {
        setMaxHp(getHp());
        getKeywords().add("守护");
        getKeywords().add("圣盾");
        addEffects(new Effect(this,this, EffectTiming.DeathRattle, obj->{
            ownerPlayer().summon(List.of(
                createCard(ccjqr.class),createCard(ccjqr.class),createCard(ccjqr.class)));
        }));
    }

    @Getter
    @Setter
    @CardInfo(name = "吵吵机器人", job = "中立", race = {"机械"}, rarity = CardRarity.BRONZE, cost = 2, atk = 1, hp = 2)
    public static class ccjqr extends FollowCard {

        public void init() {
            setMaxHp(getHp());
            getKeywords().add("守护");
            getKeywords().add("圣盾");
        }
    }
}
