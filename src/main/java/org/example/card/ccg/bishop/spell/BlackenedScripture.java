package org.example.card.ccg.bishop.spell;

import org.example.card.CardInfo;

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
@CardInfo(name = "漆黑法典", job = "主教", rarity = CardRarity.BRONZE, cost = 2, mark = "使1个生命值为3以下的敌方随从消失。")
public class BlackenedScripture extends SpellCard {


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
