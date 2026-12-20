package org.example.card.ccg.festival.follow;

import lombok.Getter;
import lombok.Setter;
import org.example.card.CardInfo;
import org.example.card.FollowCard;
import org.example.card.SpellCard;
import org.example.game.Play;
import org.example.system.util.Lists;

import java.util.List;
import org.example.constant.CardRarity;

@Getter
@Setter
@CardInfo(
    name = "幽灵写手",
    job = "中立",
    race = {"亡灵"},
    rarity = CardRarity.BRONZE,
    cost = 5,
    atk = 4,
    hp = 4,
    mark = """
        战吼：发现1张法术牌 压轴：再发现1张
        """
)
public class ylxs extends FollowCard {

    public void init() {
        setMaxHp(getHp());
        setPlay(new Play(()->{
            ownerPlayer().discoverCard(card -> card instanceof SpellCard,
                prototype-> {
                    ownerPlayer().addHand(prototype.copyBy(ownerPlayer()));

                    if(ownerPlayer().getPpNum()==0)
                        ownerPlayer().discoverCard(card -> card instanceof SpellCard,
                            prototype2-> ownerPlayer().addHand(prototype2.copyBy(ownerPlayer())));
                });
        }));
    }

}
