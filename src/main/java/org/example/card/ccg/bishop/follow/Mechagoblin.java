package org.example.card.ccg.bishop.follow;

import lombok.Getter;
import lombok.Setter;
import org.example.card.FollowCard;
import org.example.card._derivant.RepairMode;
import org.example.constant.CardRarity;
import org.example.constant.EffectTiming;
import org.example.game.Effect;
import org.example.system.util.Lists;

import java.util.List;

@Getter
@Setter
public class Mechagoblin extends FollowCard {
    private CardRarity rarity = CardRarity.BRONZE;
    private String name = "机甲哥布林";
    private Integer cost = 2;
    private int atk = 2;
    private int hp = 2;
    private String job = "中立";
    private List<String> race = Lists.ofStr("机械");
    private String mark = "谢幕曲：增加1张修复模式卡片到手牌中。";

    private String subMark = "";

    @Override
    public void init() {
        setMaxHp(getHp());
        addEffects(new Effect(this, this, EffectTiming.DeathRattle, card -> {
            ownerPlayer().addHand(createCard(RepairMode.class));
        }));
    }
}
