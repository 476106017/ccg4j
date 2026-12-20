package org.example.card.ccg.warlock.spell;

import lombok.Getter;
import lombok.Setter;
import org.example.card.CardInfo;
import org.example.card.FollowCard;
import org.example.card.SpellCard;
import org.example.game.GameObj;
import org.example.game.Leader;
import org.example.game.Play;
import org.example.system.util.Lists;

import java.util.ArrayList;
import java.util.List;
import org.example.constant.CardRarity;

@Getter
@Setter
@CardInfo(
    name = "灵魂之火",
    job = "术士",
    race = {"火焰"},
    rarity = CardRarity.BRONZE,
    cost = 1,
    mark = """
        造成4点伤害，随机弃1张牌
        """
)
public class Soulfire extends SpellCard {

    public void init() {
        setPlay(new Play(()->{
            List<GameObj> targetable = new ArrayList<>();
            targetable.add(info.oppositePlayer().getLeader());
            targetable.addAll(info.oppositePlayer().getAreaFollows());
            return targetable;
        },
            true,
            target->{
                if(target instanceof FollowCard followCard){
                    info.damageEffect(this,followCard,4);
                } else if (target instanceof Leader leader) {
                    leader.damaged(this,4);
                }
                ownerPlayer().abandon(1);
            }));
    }

}
