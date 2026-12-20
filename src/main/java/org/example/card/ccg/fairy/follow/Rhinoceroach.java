package org.example.card.ccg.fairy.follow;

import lombok.Getter;
import lombok.Setter;
import org.example.card.CardInfo;
import org.example.card.FollowCard;
import org.example.game.Play;
import org.example.system.util.Lists;

import java.util.List;

import static org.example.constant.CounterKey.PLAY_NUM;
import org.example.constant.CardRarity;

@Getter
@Setter
@CardInfo(
    name = "破魔虫",
    job = "妖精",
    race = {"昆虫"},
    rarity = CardRarity.SILVER,
    cost = 2,
    atk = 1,
    hp = 1,
    mark = """
        战吼：+X/+0(X是本回合使用的卡牌数)
        """,
    subMark = "X等于{}"
)
public class Rhinoceroach extends FollowCard {

    public String getSubMark() {
        return subMark.replaceAll("\\{}",ownerPlayer().getCount(PLAY_NUM)+"");
    }

    public void init() {
        setMaxHp(getHp());
        getKeywords().add("疾驰");
        setPlay(new Play(()->{
            addStatus(ownerPlayer().getCount(PLAY_NUM),0);
        }));
    }

}
