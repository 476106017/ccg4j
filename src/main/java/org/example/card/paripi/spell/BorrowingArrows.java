package org.example.card.paripi.spell;

import lombok.Getter;
import lombok.Setter;
import org.example.card.CardInfo;
import org.example.card.FollowCard;
import org.example.card.SpellCard;
import org.example.card.paripi.Kongming;
import org.example.game.Play;
import org.example.system.util.Lists;

import java.util.List;
import org.example.constant.CardRarity;

@Getter
@Setter
@CardInfo(
    name = "草船借箭",
    job = "派对咖",
    rarity = CardRarity.SILVER,
    cost = 3,
    mark = """
        敌方全体-1攻击力
        召唤1个生命值等于敌方随从数量的草船
        派对狂欢 3：并使草船获得【剧毒】
        """
)
public class BorrowingArrows extends SpellCard {

    public void init() {
        setPlay(new Play(()->{
            List<FollowCard> follows = enemyPlayer().getAreaFollowsAsFollow();
            follows.forEach(followCard -> followCard.addStatus(-1,0));
            if(follows.isEmpty())return;

            GrassBoat boat = createCard(GrassBoat.class);
            boat.setMaxHp(follows.size());
            boat.setHp(follows.size());
            ownerPlayer().summon(boat);
            if(ownerLeader() instanceof Kongming kongming){
                kongming.costPartyHotTo(3,()->boat.addKeyword("剧毒"));
            }
        }));
    }

    @Getter
    @Setter
    @CardInfo(
        name = "草船",
        job = "派对咖",
        rarity = CardRarity.BRONZE,
        cost = 1,
        atk = 0,
        hp = 1,
        mark = """
        """
    )
    public static class GrassBoat extends FollowCard {

        public void init() {
            setMaxHp(getHp());
            getKeywords().add("守护");
        }
    }

}
