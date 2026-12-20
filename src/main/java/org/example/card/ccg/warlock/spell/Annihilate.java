package org.example.card.ccg.warlock.spell;

import lombok.Getter;
import lombok.Setter;
import org.example.card.CardInfo;
import org.example.card.FollowCard;
import org.example.card.SpellCard;
import org.example.game.Play;
import org.example.system.util.Lists;

import java.util.List;
import org.example.constant.CardRarity;

@Getter
@Setter
@CardInfo(
    name = "灭杀",
    job = "术士",
    race = {"邪能"},
    rarity = CardRarity.BRONZE,
    cost = 2,
    mark = """
        对指定敌方随从造成15点伤害
        过量的伤害由己方主战者承受
        """
)
public class Annihilate extends SpellCard {

    public void init() {
        setPlay(new Play(()->
                enemyPlayer().getAreaFollowsAsGameObj()
            ,
            true,
            target->{
                FollowCard followCard = (FollowCard) target;
                info.damageEffect(this,followCard,15);
                if(followCard.getHp()<0){
                    info.damageEffect(this,ownerLeader(),-followCard.getHp());
                }
            }
        ));
    }

}
