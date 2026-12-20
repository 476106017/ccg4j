package org.example.card.ccg.bishop.follow;

import org.example.card.CardInfo;

import lombok.Getter;
import lombok.Setter;
import org.example.card.FollowCard;

import org.example.constant.CardRarity;
import org.example.constant.EffectTiming;
import org.example.game.Effect;
import org.example.game.Play;
import org.example.system.util.Lists;

import java.util.List;

@Getter
@Setter
@CardInfo(
    name = "独角兽骑士",
    job = "主教",
    rarity = CardRarity.SILVER,
    cost = 2,
    atk = 2,
    hp = 2,
    mark = "入场曲：增加1张独角兽卡片到手牌中。\n激励：使手牌中的1张独角兽卡片的消费-1。"
)
public class UnicornKnight extends FollowCard {

    @Override
    public void init() {
        setMaxHp(getHp());
        setPlay(new Play(() -> {
            ownerPlayer().addHand(createCard(Unicorn.class));
        }));

        addEffects(new Effect(this, this, EffectTiming.WhenLeaderSkill, card -> {
            ownerPlayer().getHand().stream()
                    .filter(c -> c instanceof Unicorn)
                    .findFirst()
                    .ifPresent(c -> {
                        c.addCost(-1);
                        info.msg(getNameWithOwner() + "使独角兽消费-1");
                    });
        }));
    }

    @Getter
    @Setter
    @CardInfo(
        name = "独角兽",
        job = "主教",
        rarity = CardRarity.TOKEN,
        cost = 2,
        atk = 2,
        hp = 2,
        mark = "自己的回合开始时，回复自己的主战者2点生命值。"
    )
    public static class Unicorn extends FollowCard {

        @Override
        public void init() {
            setMaxHp(getHp());
            addEffects(new Effect(this, this, EffectTiming.BeginTurn, card -> {
                ownerPlayer().heal(2);
            }));
        }
    }
}