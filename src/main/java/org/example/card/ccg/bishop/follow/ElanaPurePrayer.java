package org.example.card.ccg.bishop.follow;

import org.example.card.CardInfo;

import lombok.Getter;
import lombok.Setter;
import org.example.card.FollowCard;
import org.example.card.AmuletCard;
import org.example.constant.CardRarity;
import org.example.constant.EffectTiming;
import org.example.game.Effect;
import org.example.game.Play;
import org.example.system.util.Lists;

import java.util.List;

@Getter
@Setter
@CardInfo(
    name = "清纯的祈祷·艾拉",
    job = "主教",
    rarity = CardRarity.LEGENDARY,
    cost = 4,
    atk = 3,
    hp = 4,
    mark = "入场曲：召唤1个清纯的祈祷·艾拉的祈祷到战场上。\n激励：+2/+2。"
)
public class ElanaPurePrayer extends FollowCard {


    @Override
    public void init() {
        setMaxHp(getHp());
        setPlay(new Play(() -> {
            ownerPlayer().summon(createCard(ElanasPrayer.class));
        }));

        addEffects(new Effect(this, this, EffectTiming.WhenLeaderSkill, card -> {
            addStatus(2, 2);
        }));
    }

    @Getter
    @Setter
    @CardInfo(name = "清纯的祈祷·艾拉的祈祷", job = "主教", rarity = CardRarity.TOKEN, cost = 3, mark = "每当自己的主战者回复生命值时，使自己的所有随从+1/+1。")
    public static class ElanasPrayer extends AmuletCard {


        public void init() {
            addEffects(new Effect(this, this, EffectTiming.WhenAtArea, card -> {
                ownerLeader().addEffect(new Effect(
                        this,
                        ownerLeader(),
                        EffectTiming.LeaderHealed,
                        -1,
                        damage -> {
                            info.msg(getNameWithOwner() + "的效果发动！");
                            ownerPlayer().getAreaFollowsAsFollow().forEach(f -> {
                                f.addStatus(1, 1);
                            });
                        }));
            }));
        }
    }
}
