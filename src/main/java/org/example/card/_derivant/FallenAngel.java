package org.example.card._derivant;

import org.example.card.CardInfo;

import lombok.Getter;
import lombok.Setter;
import org.example.card.FollowCard;
import org.example.constant.CardRarity;
import org.example.system.util.Lists;

import java.util.List;

@Getter
@Setter
@CardInfo(name = "堕天使", job = "中立", rarity = CardRarity.BRONZE, cost = 1, atk = 1, hp = 1)
public class FallenAngel extends FollowCard {

    public FallenAngel() {
    }

    public FallenAngel(int atk, int hp) {
        this.atk = atk;
        this.hp = hp;
        if (atk == 5) {
            this.cost = 4;
        }
    }

    @Override
    public void init() {
        setMaxHp(getHp());
    }
}
