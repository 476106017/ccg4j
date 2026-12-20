package org.example.card.ccg.sts.amulet;

import lombok.Getter;
import lombok.Setter;
import org.example.card.CardInfo;
import org.example.card.AmuletCard;
import org.example.card.Card;
import org.example.card.FollowCard;
import org.example.constant.EffectTiming;
import org.example.game.Effect;
import org.example.system.util.Lists;

import java.util.List;
import org.example.constant.CardRarity;

@Getter
@Setter
@CardInfo(
    name = "操控现实",
    job = "杀戮尖塔",
    rarity = CardRarity.BRONZE,
    cost = 2,
    mark = """
        所有临时卡片都会升级（随从则会进化）
        """
)
public class MasterReality extends AmuletCard {

    public void init() {
        addEffects(new Effect(this,this, EffectTiming.WhenCreateCard,
            obj->{
                Card card = (Card)obj;
                card.upgrade();
                if(card instanceof FollowCard followCard){
                    followCard.addStatus(2,2);
                    followCard.addKeyword("突进");
                }
            }));
    }
}
