package org.example.card.ccg.druid.spell;

import lombok.Getter;
import lombok.Setter;
import org.example.card.CardInfo;
import org.example.card.Card;
import org.example.card.FollowCard;
import org.example.card.SpellCard;
import org.example.card._derivant.Derivant;
import org.example.game.GameObj;
import org.example.game.Play;
import org.example.system.util.Lists;

import java.util.List;

import static org.example.constant.CounterKey.BLOCK;
import org.example.constant.CardRarity;

@Getter
@Setter
@CardInfo(
    name = "终极感染",
    job = "德鲁伊",
    rarity = CardRarity.GOLD,
    cost = 10,
    mark = """
        造成5点伤害。抽5张牌。获得5点格挡。召唤一个5/5的僵尸。
        """
)
public class UltimateInfestation extends SpellCard {

    public void init() {
        setPlay(new Play(()->{
            final List<GameObj> targets = info.getAreaFollowsAsGameObj();
            targets.add(enemyLeader());
            targets.add(ownerLeader());
            return targets;
        },
        true,target->{
            info.damageEffect(this,target,5 );
            ownerPlayer().draw(5);
            ownerPlayer().count(BLOCK,5);
            ownerPlayer().summon(createCard(Derivant.Zombie.class,5,5));
        }));
    }

}
