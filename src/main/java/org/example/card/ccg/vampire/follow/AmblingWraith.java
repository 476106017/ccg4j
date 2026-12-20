package org.example.card.ccg.vampire.follow;

import lombok.Getter;
import lombok.Setter;
import org.example.card.CardInfo;
import org.example.card.FollowCard;
import org.example.game.Play;
import org.example.system.util.Lists;

import java.util.List;
import org.example.constant.CardRarity;

@Getter
@Setter
@CardInfo(
    name = "SV影魔",
    job = "吸血鬼",
    rarity = CardRarity.BRONZE,
    cost = 1,
    atk = 1,
    hp = 1,
    mark = """
        战吼：给予双方的主战者各1点伤害。
        """
)
public class AmblingWraith extends FollowCard {

    public void init() {
        setMaxHp(getHp());

        setPlay(new Play(()-> info.damageMulti(this,List.of(ownerLeader(),enemyLeader()),1)));
    }
}
