package org.example.card.ccg.bishop.follow;

import lombok.Getter;
import lombok.Setter;
import org.example.card.FollowCard;
import org.example.constant.CardRarity;
import org.example.system.util.Lists;

import java.util.List;

@Getter
@Setter
public class IcebreakerBeast extends FollowCard {
    private CardRarity rarity = CardRarity.BRONZE;
    private String name = "破冰兽";
    private Integer cost = 2;
    private int atk = 2;
    private int hp = 2;
    private String job = "主教";
    private List<String> race = Lists.ofStr();
    private String mark = "";

    private String subMark = "";

    @Override
    public void init() {
        setMaxHp(getHp());
    }
}
