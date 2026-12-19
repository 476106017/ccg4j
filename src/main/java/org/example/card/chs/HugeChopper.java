package org.example.card.chs;

import lombok.Getter;
import lombok.Setter;
import org.example.card.Card;
import org.example.card.FollowCard;
import org.example.constant.CardRarity;
import org.example.game.Play;
import org.example.game.PlayerInfo;
import org.example.system.util.Lists;

import java.util.List;

/** 巨型劈砍魔（r/customhearthstone） */
@Getter
@Setter
public class HugeChopper extends FollowCard {
    private CardRarity rarity = CardRarity.SILVER;
    private String name = "巨型劈砍魔";
    private Integer cost = 4;
    private int atk = 7;
    private int hp = 7;
    private String job = "中立";
    private List<String> race = Lists.ofStr("恶魔");
    private String mark = """
        战吼：从你的牌堆中发现2张牌，交给对手
        """;
    private String subMark = "";

    public void init() {
        setMaxHp(getHp());
        setPlay(new Play(() -> giveAway(2)));
    }

    private void giveAway(int left) {
        if (left <= 0) return;
        PlayerInfo me = ownerPlayer();
        PlayerInfo enemy = enemyPlayer();
        List<Card> deck = me.getDeckCopy();
        if (deck.isEmpty()) return;
        // 第二次发现放在第一次的回调里：同时发起两次发现会互相覆盖
        me.discoverCard(deck, c -> {
            if (me.getDeck().remove(c)) {
                c.changeOwner();
                enemy.addHand(c);
                info.msg(getNameWithOwner() + "把" + c.getName() + "交给了" + enemy.getName());
            }
            giveAway(left - 1);
        });
    }
}
