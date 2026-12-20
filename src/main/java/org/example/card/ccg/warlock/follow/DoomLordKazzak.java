package org.example.card.ccg.warlock.follow;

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
    name = "末日领主卡扎克",
    job = "术士",
    race = {"恶魔"},
    rarity = CardRarity.BRONZE,
    cost = 7,
    atk = 7,
    hp = 5,
    mark = """
        战吼：如果牌堆没有卡牌，则用本局对战中的舍弃卡牌填满牌堆
        """
)
public class DoomLordKazzak extends FollowCard {

    public void init() {
        setMaxHp(getHp());
        setPlay(new Play(()->{
            if(ownerPlayer().getDeck().isEmpty()){
                ownerPlayer().addDeck(ownerPlayer().getAbandon().stream().toList());
            }
        }));

    }
}
