package org.example.card.ccg.neutral.follow;

import org.example.card.CardInfo;
import org.example.card.HiddenCard;
import lombok.Getter;
import lombok.Setter;
import org.example.card.FollowCard;
import org.example.game.Play;
import org.example.system.util.Lists;

import java.util.List;

import static org.example.constant.CounterKey.ALL_COST;
import static org.example.constant.CounterKey.PLAY_NUM_ALL;
import org.example.constant.CardRarity;

@HiddenCard("需要总消耗恰好42")
@Getter
@Setter
@CardInfo(
    name = "银河系向导",
    job = "中立",
    rarity = CardRarity.GOLD,
    cost = 3,
    atk = 4,
    hp = 2,
    mark = """
        战吼：如果在卡牌上的总消耗pp恰好是42，使对手pp最大值归零；
        如果打出卡牌数恰好是42，除外对方所有的牌
        """,
    subMark = "总消耗pp等于{P}，打出卡牌数等于{C}"
)
public class TheGalaxyGuide extends FollowCard {

    public String getSubMark() {
        return subMark.replaceAll("\\{P}",ownerPlayer().getCount(ALL_COST)+"")
            .replaceAll("\\{C}",ownerPlayer().getCount(PLAY_NUM_ALL)+"");
    }

    public void init() {
        setMaxHp(getHp());
        setPlay(new Play(()->
        {
            if (ownerPlayer().getCount(ALL_COST) == 42){
                info.msg("在卡牌上的总消耗pp恰好是42，使对手pp最大值归零！");
                enemyPlayer().setPpMax(0);
            }
            if (ownerPlayer().getCount(PLAY_NUM_ALL) == 42){
                info.msg("打出卡牌数恰好是42，除外对方所有的牌！");
                info.exile(enemyPlayer().getDeckCopy());
                info.exile(enemyPlayer().getHandCopy());
                info.exile(enemyPlayer().getAreaAsCard());
                info.exile(enemyPlayer().getGraveyardCopy());
            }
            info.msg("什么也没有发生！");
        }));
    }
}
