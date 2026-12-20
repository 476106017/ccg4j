package org.example.card.ccg.fairy.follow;

import lombok.Getter;
import lombok.Setter;
import org.example.card.CardInfo;
import org.example.card.AreaCard;
import org.example.card.FollowCard;
import org.example.game.Play;
import org.example.system.util.Lists;

import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;
import org.example.constant.CardRarity;

@Getter
@Setter
@CardInfo(
    name = "远古精灵",
    job = "妖精",
    race = {"妖精"},
    rarity = CardRarity.SILVER,
    cost = 3,
    atk = 2,
    hp = 3,
    mark = """
        战吼：返回全部我方随从，并获得+X/+X（X是因此效果返回的张数）
        """
)
public class AncientElf extends FollowCard {

    public void init() {
        setMaxHp(getHp());
        getKeywords().add("守护");
        setPlay(new Play(()->{
            List<AreaCard> areaFollows = ownerPlayer().getAreaFollows();
            AtomicInteger size = new AtomicInteger();
            areaFollows.forEach(areaCard ->{
                if(areaCard != this){
                    size.getAndIncrement();
                    areaCard.backToHand();
                }
            });
            addStatus(size.get(), size.get());
        }));
    }

}
