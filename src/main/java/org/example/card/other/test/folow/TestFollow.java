package org.example.card.other.test.folow;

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
    name = "测试随从",
    job = "测试",
    rarity = CardRarity.BRONZE,
    cost = 1,
    atk = 1,
    hp = 2,
    mark = """
        """
)
public class TestFollow extends FollowCard {

    public void init() {
        setMaxHp(getHp());
//        getKeywords().add("剧毒");
        setPlay(new Play(() -> {
            getInfo().msg(hashCode() + "战吼");
            ownerPlayer().summon((TestFollow) copy());
        }));
        addEffects((new Effect(this,this, EffectTiming.Entering, obj->
            getInfo().msg(hashCode() + "入场时"))));

    }
}
