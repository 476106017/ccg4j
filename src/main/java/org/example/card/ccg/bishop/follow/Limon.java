package org.example.card.ccg.bishop.follow;

import lombok.Getter;
import lombok.Setter;
import org.example.card.FollowCard;
import org.example.card.SpellCard;
import java.util.ArrayList;
import org.example.constant.CardRarity;
import org.example.constant.EffectTiming;
import org.example.game.Effect;
import org.example.game.Play;
import org.example.system.util.Lists;

import java.util.List;

@Getter
@Setter
public class Limon extends FollowCard {
    private CardRarity rarity = CardRarity.LEGENDARY;
    private String name = "缺落的圣女·里莫尼姆";
    private Integer cost = 4;
    private int atk = 3;
    private int hp = 4;
    private String job = "主教";
    private List<String> race = Lists.ofStr("机械");
    private String mark = """
                入场曲：增加1张欠落的圣女·里莫尼姆的救济到手牌中。
                激励：给予自己的主战者「每当自己的机械随从被破坏时，增加1张欠落的圣女·里莫尼姆的救济到手牌中」的效果。
            """;
    private String subMark = "";

    @Override
    public void init() {
        setMaxHp(getHp());
        setPlay(new Play(() -> {
            ownerPlayer().addHand(createCard(LimonsSalvation.class));
        }));

        addEffects(new Effect(this, this, EffectTiming.WhenLeaderSkill, card -> {
            // Leader effect: When Machina destroyed
            ownerLeader().addEffect(new Effect(this, this, EffectTiming.WhenDestroy, list -> {
                List<FollowCard> destroyed = (List<FollowCard>) list;
                long machinaCount = destroyed.stream()
                        .filter(c -> c.getRace().contains("机械"))
                        .count();
                for (int i = 0; i < machinaCount; i++) {
                    ownerPlayer().addHand(createCard(LimonsSalvation.class));
                }
            }));
            info.msg(ownerPlayer().getName() + "获得了里莫尼姆的主战者效果！");
        }));
    }

    @Getter
    @Setter
    public static class LimonsSalvation extends SpellCard {
        private CardRarity rarity = CardRarity.TOKEN;
        private String name = "欠落的圣女·里莫尼姆的救济";
        private Integer cost = 1;
        private String job = "主教";
        private List<String> race = Lists.ofStr();
        private String mark = "使1个自己的随从获得「不被能力破坏」的效果。";

        private String subMark = "";

        @Override
        public void init() {
            setPlay(new Play(() -> new ArrayList<>(ownerPlayer().getAreaFollowsAsGameObj()),
                    true, target -> {
                        if (target instanceof FollowCard follow) {
                            follow.addKeyword("不被能力破坏");
                            info.msg(follow.getNameWithOwner() + "获得了不被能力破坏的效果！");
                        }
                    }));
        }
    }
}
