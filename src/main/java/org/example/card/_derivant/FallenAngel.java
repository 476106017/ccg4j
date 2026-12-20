package org.example.card._derivant;

import lombok.Getter;
import lombok.Setter;
import org.example.card.FollowCard;
import org.example.constant.CardRarity;
import org.example.system.util.Lists;

import java.util.List;

@Getter
@Setter
public class FallenAngel extends FollowCard {
    private CardRarity rarity = CardRarity.BRONZE;
    private String name = "堕天使";
    private Integer cost = 1;
    private int atk = 1;
    private int hp = 1;
    private String job = "中立";
    private List<String> race = Lists.ofStr();
    private String mark = "";
    private String subMark = "";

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
