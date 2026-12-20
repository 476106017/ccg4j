package org.example.card.ccg.hunter.follow;

import lombok.Getter;
import lombok.Setter;
import org.example.card.CardInfo;
import org.example.card.FollowCard;
import org.example.system.util.Lists;

import java.util.List;
import org.example.constant.CardRarity;

@Getter
@Setter
@CardInfo(name = "暴龙王克鲁什", job = "猎人", race = {"野兽"}, rarity = CardRarity.BRONZE, cost = 9, atk = 8, hp = 8)
public class KingKrush extends FollowCard {

    public void init() {
        setMaxHp(getHp());
        getKeywords().add("疾驰");
    }

}
