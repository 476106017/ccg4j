package org.example.card.anime.chainsawman.follow;

import lombok.Getter;
import lombok.Setter;
import org.example.card.CardInfo;
import org.example.card.Card;
import org.example.card.FollowCard;
import org.example.constant.EffectTiming;
import org.example.game.Effect;
import org.example.game.Play;
import org.example.system.util.Lists;

import java.util.List;
import org.example.constant.CardRarity;

@Getter
@Setter
@CardInfo(
    name = "暗之恶魔",
    job = "链锯人",
    race = {"恶魔"},
    rarity = CardRarity.GOLD,
    cost = 4,
    atk = 4,
    hp = 4,
    mark = """
        战吼：除外自己，永久失去己方战场的1格空间。主战者获得唯一效果【我方回合开始时，随机除外敌方墓地3张牌，并回复等量生命值】
        """
)
public class DarkDemon extends FollowCard {

    private int slot = 7;
    private int apposition = 1;
    public void init() {
        setMaxHp(getHp());
        setPlay(new Play(()->{
            info.exile(this);
            ownerPlayer().setAreaMax(ownerPlayer().getAreaMax() - 1);

            ownerLeader().addEffect(new Effect(this, ownerLeader(), EffectTiming.BeginTurn,() -> {
                List<Card> graveyard = org.example.system.util.Lists.randOf(enemyPlayer().getGraveyardCopy(), 3);
                if (graveyard.isEmpty()) return;
                getInfo().exile(graveyard);
                ownerPlayer().heal(graveyard.size());
            }),true);
        }));
    }
}
