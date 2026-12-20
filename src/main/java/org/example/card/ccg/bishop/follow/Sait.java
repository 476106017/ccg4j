package org.example.card.ccg.bishop.follow;

import lombok.Getter;
import lombok.Setter;
import org.example.card.FollowCard;
import org.example.constant.CardRarity;
import org.example.constant.EffectTiming;
import org.example.game.Effect;
import org.example.system.util.Lists;

import java.util.List;

@Getter
@Setter
public class Sait extends FollowCard {
    private CardRarity rarity = CardRarity.GOLD;
    private String name = "赛特";
    private Integer cost = 8;
    private int atk = 5;
    private int hp = 5;
    private String job = "主教";
    private List<String> race = Lists.ofStr();
    private String mark = "剧毒 守护 不可被能力选中\n回合结束时：回复自己的主战者3点生命值。";

    private String subMark = "";

    @Override
    public void init() {
        setMaxHp(getHp());
        getKeywords().add("剧毒");
        getKeywords().add("守护");
        getKeywords().add("不可被能力选中");

        addEffects(new Effect(this, this, EffectTiming.EndTurn, card -> {
            info.msg(getNameWithOwner() + "的效果发动！");
            ownerPlayer().heal(3);
        }));
    }
}
