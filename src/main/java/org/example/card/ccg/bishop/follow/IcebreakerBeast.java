package org.example.card.ccg.bishop.follow;

import org.example.card.CardInfo;

import lombok.Getter;
import lombok.Setter;
import org.example.card.FollowCard;
import org.example.constant.CardRarity;
import org.example.system.util.Lists;

import java.util.List;

@Getter
@Setter
@CardInfo(name = "破冰兽", job = "主教", rarity = CardRarity.BRONZE, cost = 2, atk = 2, hp = 2)
public class IcebreakerBeast extends FollowCard {


    @Override
    public void init() {
        setMaxHp(getHp());
    }
}
