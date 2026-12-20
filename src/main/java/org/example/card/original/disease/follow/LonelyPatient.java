package org.example.card.original.disease.follow;

import lombok.Getter;
import lombok.Setter;
import org.example.card.CardInfo;
import org.example.card.Card;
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
    name = "孤独患者",
    job = "疾病",
    rarity = CardRarity.BRONZE,
    cost = 1,
    atk = 1,
    hp = 1,
    mark = """
        战吼：舍弃你的手牌
        每当抽到牌，就舍弃
        """
)
public class LonelyPatient extends FollowCard {

    public void init() {
        setMaxHp(getHp());
        setPlay(new Play(
            ()-> ownerPlayer().abandon(ownerPlayer().getHandCopy())));
        addEffects(new Effect(this,this, EffectTiming.WhenDraw, obj->{
            List<Card> cards = (List<Card>) obj;
            ownerPlayer().abandon(cards);
        }));
    }
}
