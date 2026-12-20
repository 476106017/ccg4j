package org.example.card.ccg.sts.spell;

import lombok.Getter;
import lombok.Setter;
import org.example.card.CardInfo;
import org.example.card.SpellCard;
import org.example.game.Play;
import org.example.system.util.Lists;

import java.util.List;
import org.example.constant.CardRarity;

@Getter
@Setter
@CardInfo(
    name = "愤怒",
    job = "杀戮尖塔",
    rarity = CardRarity.BRONZE,
    cost = 1,
    mark = """
        对1名敌方随从造成6(8)点伤害
        将1张愤怒洗入牌堆
        """
)
public class Angry extends SpellCard {

    public void init() {
        setPlay(new Play(()->enemyPlayer().getAreaFollowsAsGameObj(),
            true,
            target->{
                info.damageEffect(this,target,isUpgrade()?8:6);
                ownerPlayer().addDeck(createCard(Angry.class));
            }
        ));
    }

}
