package org.example.card.ccg.bishop.spell;

import lombok.Getter;
import lombok.Setter;
import org.example.card.FollowCard;
import org.example.card.SpellCard;
import org.example.constant.CardRarity;
import org.example.game.Play;
import org.example.system.util.Lists;

import java.util.List;

@Getter
@Setter
public class BlackenedScripture extends SpellCard {
    private CardRarity rarity = CardRarity.BRONZE;
    private String name = "漆黑法典";
    private Integer cost = 2;
    private String job = "主教";
    private List<String> race = Lists.ofStr();
    private String mark = "使1个生命值为3以下的敌方随从消失。";

    private String subMark = "";

    @Override
    public void init() {
        setPlay(new Play(() -> enemyPlayer().getAreaFollowsAsGameObj().stream()
                .filter(c -> c instanceof FollowCard && ((FollowCard) c).getHp() <= 3)
                .toList(),
                true, target -> {
                    if (target instanceof FollowCard follow) {
                        info.exile(follow);
                    }
                }));
    }
}
