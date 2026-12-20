package org.example.card.ccg.bishop.follow;

import lombok.Getter;
import lombok.Setter;
import org.example.card.FollowCard;
import org.example.card._derivant.RepairMode;
import org.example.constant.CardRarity;
import org.example.constant.EffectTiming;
import org.example.game.Effect;
import org.example.game.Play;
import org.example.system.util.Lists;

import java.util.List;

@Getter
@Setter
public class RobowhipReverend extends FollowCard {
    private CardRarity rarity = CardRarity.BRONZE;
    private String name = "机械腕祈祷师";
    private Integer cost = 2;
    private int atk = 2;
    private int hp = 2;
    private String job = "主教";
    private List<String> race = Lists.ofStr("机械");
    private String mark = "入场曲：给予1个其他的自己的机械随从+1/+0效果。\n激励：增加1张修复模式卡片到手牌中。";

    private String subMark = "";

    @Override
    public void init() {
        setMaxHp(getHp());
        setPlay(new Play(() -> ownerPlayer().getAreaFollowsAsGameObj().stream()
                .filter(c -> c != this && c instanceof FollowCard && ((FollowCard) c).getRace().contains("机械"))
                .toList(),
                true, target -> {
                    if (target instanceof FollowCard follow) {
                        follow.addStatus(1, 0);
                    }
                }));

        addEffects(new Effect(this, this, EffectTiming.WhenLeaderSkill, card -> {
            ownerPlayer().addHand(createCard(RepairMode.class));
        }));
    }
}
