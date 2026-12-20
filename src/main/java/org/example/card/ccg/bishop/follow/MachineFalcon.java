package org.example.card.ccg.bishop.follow;

import lombok.Getter;
import lombok.Setter;
import org.example.card.FollowCard;
import org.example.constant.CardRarity;
import org.example.game.Play;
import org.example.system.util.Lists;

import java.util.List;

@Getter
@Setter
public class MachineFalcon extends FollowCard {
    private CardRarity rarity = CardRarity.BRONZE;
    private String name = "机械隼";
    private Integer cost = 2;
    private int atk = 2;
    private int hp = 1;
    private String job = "主教";
    private List<String> race = Lists.ofStr("机械");
    private String mark = "入场曲:给予1个自己的机械随从「突进」效果。";
    private String subMark = "";

    @Override
    public void init() {
        setMaxHp(getHp());
        setPlay(new Play(() -> ownerPlayer().getAreaFollowsAsGameObj().stream()
                .filter(c -> c != this && c instanceof FollowCard && ((FollowCard) c).getRace().contains("机械"))
                .toList(),
                true, target -> {
                    if (target instanceof FollowCard follow) {
                        follow.addKeyword("突进");
                    }
                }));
    }
}
