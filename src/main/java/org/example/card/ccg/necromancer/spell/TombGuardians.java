package org.example.card.ccg.necromancer.spell;

import lombok.Getter;
import lombok.Setter;
import org.example.card.CardInfo;
import org.example.card.AreaCard;
import org.example.card.SpellCard;
import org.example.card._derivant.Derivant;
import org.example.game.Play;
import org.example.system.util.Lists;

import java.util.ArrayList;
import java.util.List;
import org.example.constant.CardRarity;

@Getter
@Setter
@CardInfo(
    name = "坟墓守卫",
    job = "死灵术士",
    rarity = CardRarity.BRONZE,
    cost = 4,
    mark = """
        召唤2个具有【守护】的僵尸
        死灵术 4：并获得【复生】
        """
)
public class TombGuardians extends SpellCard {

    public void init() {
        setPlay(new Play(()->{
            List<AreaCard> zombies = new ArrayList<>();
            zombies.add(createCard(Derivant.Zombie.class,"守护"));
            zombies.add(createCard(Derivant.Zombie.class,"守护"));
            ownerPlayer().summon(zombies);
            ownerPlayer().costGraveyardCountTo(4,()->
                zombies.forEach(zombie-> zombie.addKeyword("复生")));
        }));
    }

}
