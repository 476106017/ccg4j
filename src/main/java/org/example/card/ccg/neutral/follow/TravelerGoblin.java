package org.example.card.ccg.neutral.follow;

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
    name = "哥布林旅行家",
    job = "中立",
    race = {"哥布林"},
    rarity = CardRarity.BRONZE,
    cost = 1,
    atk = 1,
    hp = 1,
    mark = """
        战吼：如果是第1回合，则抽1张牌；
        如果回合数大于8，则回复主战者8点生命，并获得+2/+2、突进
        """,
    subMark = "回合数等于{turn}"
)
public class TravelerGoblin extends FollowCard {

    public boolean isDash = false;

    public String getSubMark() {
        return subMark.replaceAll("\\{turn}",info.getTurn()+"");
    }

    public void init() {
        setMaxHp(getHp());
        setPlay(new Play(()->{
                int turn = info.getTurn();
                if(turn ==1){
                    ownerPlayer().draw(1);
                } else if (turn >= 8) {
                    ownerPlayer().heal(8);
                    addStatus(2,2);
                    addKeyword("突进");
                }else{
                    info.msg(getName() + "战吼后什么也没有发生！");
                }
            }));

    }

}
