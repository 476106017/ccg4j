package org.example.card.ccg.paladin.spell;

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
    name = "招架",
    job = "圣骑士",
    rarity = CardRarity.BRONZE,
    cost = 3,
    mark = """
        我方主战者获得【圣盾】
        """
)
public class Parry extends SpellCard {

    public void init() {
        getKeywords().add("速攻");
        setPlay(new Play(()-> ownerPlayer().count("圣盾")));
    }

}
