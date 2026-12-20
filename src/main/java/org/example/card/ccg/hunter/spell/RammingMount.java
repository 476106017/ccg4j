package org.example.card.ccg.hunter.spell;

import lombok.Getter;
import lombok.Setter;
import org.example.card.CardInfo;
import org.example.card.FollowCard;
import org.example.card.SpellCard;
import org.example.constant.EffectTiming;
import org.example.game.Effect;
import org.example.game.Play;
import org.example.system.util.Lists;

import java.util.List;
import org.example.constant.CardRarity;

@Getter
@Setter
@CardInfo(
    name = "山羊坐骑",
    job = "猎人",
    rarity = CardRarity.BRONZE,
    cost = 3,
    mark = """
        使1个我方随从获得+2/+2、【远程】、和【亡语：召唤1只山羊】
        """
)
public class RammingMount extends SpellCard {

    public void init() {
        setPlay(new Play(
            ()->ownerPlayer().getAreaFollowsAsGameObj(), true,
            target->{
                FollowCard followCard = (FollowCard) target;
                followCard.addStatus(2,2);
                followCard.addKeyword("远程");
                followCard.addEffects((new Effect(this,followCard, EffectTiming.DeathRattle, obj->
                    followCard.ownerPlayer().summon(createCard(TavishsRam.class))
                )));
            }));
    }

    @Getter
    @Setter
    @CardInfo(name = "塔维什的山羊", job = "猎人", race = {"野兽"}, rarity = CardRarity.BRONZE, cost = 2, atk = 2, hp = 2)
    public static class TavishsRam extends FollowCard {

        public void init() {
            setMaxHp(getHp());
            getKeywords().add("远程");
        }
    }
}
