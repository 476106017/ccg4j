package org.example.card.ccg.bishop.follow;

import org.example.card.CardInfo;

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
@CardInfo(
    name = "缺落的圣女·里莫尼姆",
    job = "主教",
    race = {"机械"},
    rarity = CardRarity.LEGENDARY,
    cost = 4,
    atk = 3,
    hp = 4,
    mark = """
                入场曲：增加1张欠落的圣女·里莫尼姆的救济到手牌中。
                激励：给予自己的主战者「每当自己的机械随从被破坏时，增加1张欠落的圣女·里莫尼姆的救济到手牌中」的效果。
            """
)
public class Limon extends FollowCard {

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
    @CardInfo(name = "欠落的圣女·里莫尼姆的救济", job = "主教", rarity = CardRarity.TOKEN, cost = 1, mark = "使1个自己的随从获得「不被能力破坏」的效果。")
    public static class LimonsSalvation extends SpellCard {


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
