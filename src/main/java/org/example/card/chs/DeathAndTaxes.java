package org.example.card.chs;

import lombok.Getter;
import lombok.Setter;
import org.example.card.Card;
import org.example.card.CardInfo;
import org.example.card.SpellCard;
import org.example.constant.CardRarity;
import org.example.constant.EffectTiming;
import org.example.game.Effect;
import org.example.game.Leader;
import org.example.game.Play;

import java.util.List;

/** 不死与税收（r/customhearthstone；原版的“任务”改为挂在主战者身上的效果） */
@Getter
@Setter
@CardInfo(
    name = "不死与税收",
    job = "中立",
    rarity = CardRarity.SILVER,
    cost = 1,
    mark = """
        抽1张牌
        主战者获得任务：使用抽到的那张牌后，将1张【不死与税收】加入手牌
        """
)
public class DeathAndTaxes extends SpellCard {

    public void init() {
        setPlay(new Play(() -> {
            List<Card> drawn = ownerPlayer().draw(1);
            if (drawn.isEmpty() || !ownerPlayer().getHand().contains(drawn.getFirst())) return;
            Card target = drawn.getFirst();
            Effect[] quest = new Effect[1];
            quest[0] = new Effect(this, ownerLeader(), EffectTiming.WhenPlay,
                card -> card == target,
                card -> {
                    Leader leader = ownerLeader();
                    leader.getEffects().remove(quest[0]);
                    leader.getAffectingCards().remove(this);
                    info.msg(ownerPlayer().getName() + "完成任务：使用了" + target.getName() + "，获得1张不死与税收");
                    ownerPlayer().addHand(createCard(DeathAndTaxes.class));
                });
            ownerLeader().addEffect(quest[0], false);// 可以同时挂多个任务
            info.msg(ownerPlayer().getName() + "接受任务：使用" + target.getName());
        }));
    }
}
