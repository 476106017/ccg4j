package org.example.card.ccg.vampire.amulet;

import lombok.Getter;
import lombok.Setter;
import org.example.card.CardInfo;
import org.example.card.AmuletCard;
import org.example.card.FollowCard;
import org.example.constant.EffectTiming;
import org.example.game.Effect;
import org.example.system.util.Lists;

import java.util.ArrayList;
import java.util.List;
import org.example.constant.CardRarity;

@Getter
@Setter
@CardInfo(
    name = "鲜血花园",
    job = "吸血鬼",
    rarity = CardRarity.BRONZE,
    cost = 1,
    mark = """
        回合结束时：给予双方的主战者各1点伤害。
        """
)
public class BloodfedFlowerbed extends AmuletCard {

    List<FollowCard> effectFollows = new ArrayList<>();

    public void init() {
        setCountDown(4);
        addEffects((new Effect(this,this,
            EffectTiming.EndTurn, obj -> info.damageMulti(this,List.of(ownerLeader(),enemyLeader()),1))));
    }

}
