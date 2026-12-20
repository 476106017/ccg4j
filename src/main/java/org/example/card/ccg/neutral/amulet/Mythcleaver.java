package org.example.card.ccg.neutral.amulet;

import lombok.Getter;
import lombok.Setter;
import org.example.card.CardInfo;
import org.example.card.AmuletCard;
import org.example.card.FollowCard;
import org.example.constant.EffectTiming;
import org.example.game.Effect;
import org.example.game.Play;
import org.example.system.util.Lists;

import java.util.ArrayList;
import java.util.List;
import org.example.constant.CardRarity;

@Getter
@Setter
@CardInfo(
    name = "神话战剑",
    job = "中立",
    rarity = CardRarity.GOLD,
    cost = 6,
    mark = """
        战吼：除外敌方的1个护符
        回合结束时：随机除外敌方1个随从
        """
)
public class Mythcleaver extends AmuletCard {

    List<FollowCard> effectFollows = new ArrayList<>();

    public void init() {
        setCountDown(3);
        setPlay(new Play(()->enemyPlayer().getAreaAsGameObjBy(card -> card instanceof AmuletCard),
            false,
            obj-> info.exile((AmuletCard) obj)));
        addEffects((new Effect(this,this,
            EffectTiming.EndTurn, obj -> info.exile(enemyPlayer().getAreaRandomFollow()))));
    }

}
