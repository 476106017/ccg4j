package org.example.card.ccg.bishop.follow;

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
public class Kira extends FollowCard {
    private CardRarity rarity = CardRarity.GOLD;
    private String name = "宝石巫女·基拉";
    private Integer cost = 2;
    private int atk = 2;
    private int hp = 2;
    private String job = "主教";
    private List<String> race = Lists.ofStr();
    private String mark = "入场曲：随机将1张消费为1的主教随从卡或主教护符卡，由自己的牌堆抽取到手牌中。";
    private String subMark = "";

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
