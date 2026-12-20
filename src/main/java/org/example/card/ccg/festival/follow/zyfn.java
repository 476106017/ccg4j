package org.example.card.ccg.festival.follow;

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
    name = "自由飞鸟",
    job = "中立",
    race = {"野兽"},
    rarity = CardRarity.BRONZE,
    cost = 4,
    atk = 2,
    hp = 2,
    mark = """
        战吼：获得+X/+X（X是本局对战中使用自由飞鸟的数量）
        """,
    subMark = "X等于{}"
)
public class zyfn extends FollowCard {

    public String getSubMark() {
        return subMark.replaceAll("\\{}",ownerPlayer().getCount(getName())+"");
    }

    public void init() {
        setMaxHp(getHp());
        getKeywords().add("疾驰");
        setPlay(new Play(()->{
            Integer x = ownerPlayer().getCount(getName());
            if(x>0) addStatus(x,x);

            ownerPlayer().count(getName());
        }));
    }

}
