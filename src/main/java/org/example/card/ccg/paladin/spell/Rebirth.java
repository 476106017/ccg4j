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
    name = "重生",
    job = "圣骑士",
    rarity = CardRarity.BRONZE,
    cost = 10,
    mark = """
        使你的主战者如获新生（净化所有效果并变为40生命值）
        """
)
public class Rebirth extends SpellCard {

    public void init() {
        setPlay(new Play(()-> {
            ownerLeader().getEffects().clear();
            ownerPlayer().setHpMax(40);
            ownerPlayer().setHp(40);
        }));
    }

}
