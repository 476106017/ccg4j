package org.example.card.ccg.bishop.follow;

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
public class UnicornKnight extends FollowCard {
    private CardRarity rarity = CardRarity.SILVER;
    private String name = "独角兽骑士";
    private Integer cost = 2;
    private int atk = 2;
    private int hp = 2;
    private String job = "主教";
    private List<String> race = Lists.ofStr();
    private String mark = "入场曲：增加1张独角兽卡片到手牌中。\n激励：使手牌中的1张独角兽卡片的消费-1。";
    private String subMark = "";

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
    public static class Unicorn extends FollowCard {
        private CardRarity rarity = CardRarity.TOKEN;
        private String name = "独角兽";
        private Integer cost = 2;
        private int atk = 2;
        private int hp = 2;
        private String job = "主教";
        private List<String> race = Lists.ofStr();
        private String mark = "自己的回合开始时，回复自己的主战者2点生命值。";
        private String subMark = "";

        @Override
        public void init() {
            setMaxHp(getHp());
            addEffects(new Effect(this, this, EffectTiming.BeginTurn, card -> {
                ownerPlayer().heal(2);
            }));
        }
    }
}