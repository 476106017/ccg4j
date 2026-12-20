package org.example.card.ccg.necromancer.follow;

import lombok.Getter;
import lombok.Setter;
import org.example.card.CardInfo;
import org.example.card.FollowCard;
import org.example.card._derivant.Derivant;
import org.example.game.Play;
import org.example.system.util.Lists;

import java.util.List;
import org.example.constant.CardRarity;

@Getter
@Setter
@CardInfo(
    name = "僵尸新娘",
    job = "死灵术士",
    rarity = CardRarity.BRONZE,
    cost = 5,
    atk = 4,
    hp = 4,
    mark = """
        战吼：召唤1个怨灵，死灵术 X：这个怨灵获得+X/+X
        （X不大于8）
        """
)
public class CorpseBride extends FollowCard {

    public void init() {
        setMaxHp(getHp());
        setPlay(new Play(()->{
            Derivant.Ghost ghost = createCard(Derivant.Ghost.class);
            ownerPlayer().costMoreGraveyardCountTo(8,x -> ghost.addStatus(x,x));
            ownerPlayer().summon(ghost);// 原来只创建、加了属性，没召唤到场上
        }));
    }
}
