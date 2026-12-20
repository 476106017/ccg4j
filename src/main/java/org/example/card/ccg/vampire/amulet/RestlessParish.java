package org.example.card.ccg.vampire.amulet;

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
    name = "诡谲的幽暗街道",
    job = "吸血鬼",
    rarity = CardRarity.BRONZE,
    cost = 0,
    mark = """
        战吼：给予自己的主战者1点伤害。
        亡语：抽取1张卡片。
        """
)
public class RestlessParish extends AmuletCard {

    List<FollowCard> effectFollows = new ArrayList<>();

    public void init() {
        setCountDown(1);
        setPlay(new Play(()->info.damageEffect(this,ownerLeader(),1)));
        addEffects((new Effect(this,this,
            EffectTiming.DeathRattle, obj -> ownerPlayer().draw(1))));
    }

}
