package org.example.card.ccg.neutral.spell;

import lombok.Getter;
import lombok.Setter;
import org.example.card.CardInfo;
import org.example.card.AreaCard;
import org.example.card.SpellCard;
import org.example.game.Play;
import org.example.system.util.Lists;

import java.util.ArrayList;
import java.util.List;
import org.example.constant.CardRarity;

@Getter
@Setter
@CardInfo(
    name = "世界陨灭",
    job = "中立",
    race = {"灾厄"},
    rarity = CardRarity.BRONZE,
    cost = 2,
    mark = """
        破坏双方场上费用5以上的随从
        如果是第10回合后，则再破坏敌方场上所有随从
        """,
    subMark = "当前是第{}回合"
)
public class PlanetaryFracture extends SpellCard {

    public String getSubMark() {
        return subMark.replaceAll("\\{}",info.getTurn()+"");
    }

    public void init() {
        setPlay(new Play(()->{
            List<AreaCard> toDestroy = new ArrayList<>();
            toDestroy.addAll(ownerPlayer().getAreaFollowsBy(followCard -> followCard.getCost()>5));
            toDestroy.addAll(enemyPlayer().getAreaFollowsBy(followCard -> followCard.getCost()>5));
            destroy(toDestroy);

            if(info.getTurn()>=10)
                destroy(enemyPlayer().getArea());
        }));
    }

}
