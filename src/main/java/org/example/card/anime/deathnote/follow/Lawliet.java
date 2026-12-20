package org.example.card.anime.deathnote.follow;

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
    name = "Lawliet",
    job = "死亡笔记",
    race = {"人类"},
    rarity = CardRarity.BRONZE,
    cost = 1,
    atk = 1,
    hp = 1,
    mark = """
        战吼：使用L作为名字
        """
)
public class Lawliet  extends FollowCard {

    public void init() {
        setMaxHp(getHp());
        setPlay(new Play(()->setName("L")));
    }
}
