package org.example.card.ccg.vampire.spell;

import lombok.Getter;
import lombok.Setter;
import org.example.card.CardInfo;
import org.example.card.SpellCard;
import org.example.card.ccg.hunter.follow.BattyGuest;
import org.example.game.Play;
import org.example.system.util.Lists;

import java.util.List;
import org.example.constant.CardRarity;

@Getter
@Setter
@CardInfo(
    name = "给仆从的礼物",
    job = "吸血鬼",
    rarity = CardRarity.BRONZE,
    cost = 0,
    mark = """
        给予双方的主战者各1点伤害。
        于双方的战场上各召唤1只饥渴的蝙蝠。
        """
)
public class GiftForBloodkin extends SpellCard {

    public void init() {
        setPlay(new Play(()->{
                info.damageMulti(this,List.of(ownerLeader(),enemyLeader()),1);
                ownerPlayer().summon(createCard(BattyGuest.ThirstyBat.class));
                enemyPlayer().summon(createEnemyCard(BattyGuest.ThirstyBat.class));
            }
        ));
    }

}
