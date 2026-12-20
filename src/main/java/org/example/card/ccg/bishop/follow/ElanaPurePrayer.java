package org.example.card.ccg.bishop.follow;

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
public class ElanaPurePrayer extends FollowCard {
    private CardRarity rarity = CardRarity.LEGENDARY;
    private String name = "清纯的祈祷·艾拉";
    private Integer cost = 4;
    private int atk = 3;
    private int hp = 4;
    private String job = "主教";
    private List<String> race = Lists.ofStr();
    private String mark = "入场曲：召唤1个清纯的祈祷·艾拉的祈祷到战场上。\n激励：+2/+2。";

    private String subMark = "";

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
    public static class ElanasPrayer extends AmuletCard {
        private CardRarity rarity = CardRarity.TOKEN;
        private String name = "清纯的祈祷·艾拉的祈祷";
        private Integer cost = 3;
        private String job = "主教";
        private List<String> race = Lists.ofStr();
        private String mark = "每当自己的主战者回复生命值时，使自己的所有随从+1/+1。";

        private String subMark = "";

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
