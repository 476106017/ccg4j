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
public class Hector extends FollowCard {
    private CardRarity rarity = CardRarity.LEGENDARY;
    private String name = "圣骑士·赫克托";
    private Integer cost = 7;
    private int atk = 5;
    private int hp = 6;
    private String job = "主教";
    private List<String> race = Lists.ofStr();
    private String mark = "入场曲：如果自己手牌中的机械卡片张数为3张以上，则会获得「突进」与「守护」效果。给予其他自己的随从全体+X/+X效果。X为「自己已使用的机械卡片张数」。";

    private String subMark = "";

    @Override
    public void init() {
        setMaxHp(getHp());
        setPlay(new Play(() -> {
            // Check hand Machina count
            long handMachina = ownerPlayer().getHand().stream()
                    .filter(c -> c.getRace().contains("机械"))
                    .count();
            if (handMachina >= 3) {
                addKeyword("突进");
                addKeyword("守护");
            }

            // Buff others based on played Machina count
            int playedMachina = ownerPlayer().getCount("已使用机械卡片数");

            if (playedMachina > 0) {
                ownerPlayer().getAreaFollowsAsFollow().stream()
                        .filter(f -> f != this)
                        .forEach(f -> {
                            f.addStatus(playedMachina, playedMachina);
                        });
            }
        }));
    }
}
