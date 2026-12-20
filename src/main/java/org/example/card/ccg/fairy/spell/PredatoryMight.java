package org.example.card.ccg.fairy.spell;

import lombok.Getter;
import lombok.Setter;
import org.example.card.CardInfo;
import org.example.card.FollowCard;
import org.example.card.SpellCard;
import org.example.game.Play;
import org.example.system.util.Lists;

import java.util.Comparator;
import java.util.List;
import org.example.constant.CardRarity;

@Getter
@Setter
@CardInfo(
    name = "强者的威严",
    job = "妖精",
    rarity = CardRarity.SILVER,
    cost = 2,
    mark = """
        给予1个攻击力最低的敌方从者5点伤害。
        """
)
public class PredatoryMight extends SpellCard {

    public void init() {
        setPlay(new Play(()->{
            enemyPlayer().getAreaFollowsAsFollow().stream().min(Comparator.comparingInt(FollowCard::getAtk))
                .ifPresent(followCard -> {
                info.damageEffect(this,followCard,5);
            });
        }));
    }
}
