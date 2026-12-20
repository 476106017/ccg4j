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
public class TenderRabbitHealer extends FollowCard {
    private CardRarity rarity = CardRarity.BRONZE;
    private String name = "温情的兔耳治愈师";
    private Integer cost = 1;
    private int atk = 1;
    private int hp = 2;
    private String job = "主教";
    private List<String> race = Lists.ofStr();
    private String mark = "入场曲：回复自己的主战者1点生命值。";
    private String subMark = "";

    @Override
    public void init() {
        setMaxHp(getHp());
        setPlay(new Play(() -> {
            ownerPlayer().heal(1);
        }));
    }
}
