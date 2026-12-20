package org.example.card.ccg.rogue.follow;

import lombok.Getter;
import lombok.Setter;
import org.example.card.CardInfo;
import org.example.card.FollowCard;
import org.example.constant.EffectTiming;
import org.example.game.Effect;
import org.example.system.util.Lists;

import java.util.List;
import java.util.function.Consumer;
import org.example.constant.CardRarity;

@Getter
@Setter
@CardInfo(
    name = "兜帽哥布林",
    job = "潜行者",
    race = {"哥布林"},
    rarity = CardRarity.BRONZE,
    cost = 3,
    atk = 1,
    hp = 5,
    mark = """
        若此卡在场上，超抽时从敌方牌堆偷取卡牌
        """
)
public class GoblinHood extends FollowCard {

    private Consumer<Integer> oldOverDraw;
    private Consumer<Integer> newOverDraw;

    public void init() {
        setMaxHp(getHp());

        addEffects(new Effect(this,this, EffectTiming.WhenAtArea,()->{
            oldOverDraw = ownerLeader().getOverDraw();
            newOverDraw = integer -> ownerPlayer().steal(integer);
            ownerLeader().setOverDraw(newOverDraw);
        }));
        addEffects(new Effect(this,this, EffectTiming.WhenNoLongerAtArea,()->{
            if(newOverDraw == ownerLeader().getOverDraw())
                ownerLeader().setOverDraw(oldOverDraw);
        }));
    }
}
