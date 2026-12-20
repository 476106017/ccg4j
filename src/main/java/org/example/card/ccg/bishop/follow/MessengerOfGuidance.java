package org.example.card.ccg.bishop.follow;

import org.example.card.CardInfo;

import lombok.Getter;
import lombok.Setter;
import org.example.card.FollowCard;
import org.example.constant.CardRarity;
import org.example.game.Play;
import org.example.system.util.Lists;

import java.util.List;

@Getter
@Setter
@CardInfo(name = "路标的使者", job = "主教", rarity = CardRarity.BRONZE, cost = 2, atk = 2, hp = 2, mark = "入场曲：抽取1张卡片。")
public class MessengerOfGuidance extends FollowCard {


    @Override
    public void init() {
        setMaxHp(getHp());
        setPlay(new Play(() -> {
            ownerPlayer().draw(1);
        }));
    }
}
