package org.example.card.ccg.bishop.follow;

import org.example.card.CardInfo;

import lombok.Getter;
import lombok.Setter;
import org.example.card.AmuletCard;
import org.example.card.FollowCard;
import org.example.constant.CardRarity;
import org.example.game.Play;
import org.example.system.util.Lists;

import java.util.List;

@Getter
@Setter
@CardInfo(
    name = "宝石巫女·基拉",
    job = "主教",
    rarity = CardRarity.GOLD,
    cost = 2,
    atk = 2,
    hp = 2,
    mark = "入场曲：随机将1张消费为1的主教随从卡或主教护符卡，由自己的牌堆抽取到手牌中。"
)
public class Kira extends FollowCard {

    @Override
    public void init() {
        setMaxHp(getHp());
        setPlay(new Play(() -> {
            List<org.example.card.Card> targets = ownerPlayer().getDeck().stream()
                    .filter(c -> c.getCost() == 1 && "主教".equals(c.getJob()) &&
                            (c instanceof FollowCard || c instanceof AmuletCard))
                    .toList();
            
            if (!targets.isEmpty()) {
                org.example.card.Card drawn = Lists.randOf(targets);
                ownerPlayer().getDeck().remove(drawn);
                ownerPlayer().addHand(drawn);
                info.msg(getNameWithOwner() + "抽取了" + drawn.getName());
            }
        }));
    }
}
