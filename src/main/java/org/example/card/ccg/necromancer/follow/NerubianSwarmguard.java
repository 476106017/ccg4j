package org.example.card.ccg.necromancer.follow;

import lombok.Getter;
import lombok.Setter;
import org.example.card.CardInfo;
import org.example.card.AreaCard;
import org.example.card.FollowCard;
import org.example.game.Play;
import org.example.system.util.Lists;

import java.util.ArrayList;
import java.util.List;
import org.example.constant.CardRarity;

@Getter
@Setter
@CardInfo(
    name = "蛛魔护群守卫",
    job = "死灵术士",
    rarity = CardRarity.BRONZE,
    cost = 4,
    atk = 1,
    hp = 3,
    mark = """
        战吼：召唤该随从的2个复制
        """
)
public class NerubianSwarmguard extends FollowCard {

    public void init() {
        setMaxHp(getHp());
        setPlay(new Play(()->{
            List<AreaCard> list = new ArrayList<>();
            list.add((AreaCard) copy());
            list.add((AreaCard) copy());
            ownerPlayer().summon(list);
        }));
    }
}
