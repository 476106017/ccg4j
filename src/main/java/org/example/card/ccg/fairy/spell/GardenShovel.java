package org.example.card.ccg.fairy.spell;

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
    name = "花园铲子",
    job = "妖精",
    rarity = CardRarity.BRONZE,
    cost = 1,
    mark = """
        铲掉你的一个随从
        """
)
public class GardenShovel extends SpellCard {

    public void init() {
        getKeywords().add("灵魂绑定");
        setPlay(new Play(
            ()->ownerPlayer().getAreaFollowsAsGameObj(),
            true,
            target->{
                if(target!=null){
                    FollowCard followCard = (FollowCard) target;
                    info.exile(followCard);
                }
            }));
    }
}
