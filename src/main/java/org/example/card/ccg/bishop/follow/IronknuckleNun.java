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
public class IronknuckleNun extends FollowCard {
    private CardRarity rarity = CardRarity.SILVER;
    private String name = "铁腕女修道士";
    private Integer cost = 3;
    private int atk = 2;
    private int hp = 3;
    private String job = "主教";
    private List<String> race = Lists.ofStr("机械");
    private String mark = "入场曲：增加1张修复模式卡片到手牌中。\n激励：增加1张修复模式卡片到手牌中，并使其消费转变为0。";

    private String subMark = "";

    @Override
    public void init() {
        setMaxHp(getHp());
        setPlay(new Play(() -> {
            ownerPlayer().addHand(createCard(RepairMode.class));
        }));

        addEffects(new Effect(this, this, EffectTiming.WhenLeaderSkill, card -> {
            RepairMode token = createCard(RepairMode.class);
            token.setCost(0);
            ownerPlayer().addHand(token);
        }));
    }
}
