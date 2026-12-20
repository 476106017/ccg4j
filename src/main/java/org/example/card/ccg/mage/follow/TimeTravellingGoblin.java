package org.example.card.ccg.mage.follow;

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
    name = "时间旅行的地精",
    job = "法师",
    race = {"哥布林"},
    rarity = CardRarity.BRONZE,
    cost = 3,
    atk = 2,
    hp = 2,
    mark = """
       战吼：如果牌堆没有牌，则轮回1张法师法术牌。抽1张牌。
        """
)
public class TimeTravellingGoblin extends FollowCard {

    public void init() {
        setMaxHp(getHp());
        setPlay(new Play(()->{
            if(ownerPlayer().getDeck().isEmpty()){
                ownerPlayer().transmigration(card ->
                    card instanceof SpellCard spellCard && "法师".equals(spellCard.getJob()),1);
            }
        }));

    }
}
