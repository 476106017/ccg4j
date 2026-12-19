package org.example.card.chs;

import lombok.Getter;
import lombok.Setter;
import org.example.card.FollowCard;
import org.example.card.SpellCard;
import org.example.constant.CardRarity;
import org.example.game.GameObj;
import org.example.game.Play;
import org.example.system.util.Lists;

import java.util.List;

/** 坏透（r/customhearthstone，致敬万智牌同名卡） */
@Getter
@Setter
public class Damnation extends SpellCard {
    private CardRarity rarity = CardRarity.LEGENDARY;
    public Integer cost = 4;
    public String name = "坏透";
    public String job = "中立";
    private List<String> race = Lists.ofStr();
    public String mark = """
        抉择：
        ①破坏1个随从；
        ②额外消耗4PP，破坏所有随从。
        被本法术破坏的随从失去【复生】
        """;
    public String subMark = "";
    /** 客户端显示的抉择选项 */
    private List<String> choices = List.of("破坏1个随从", "额外消耗4PP：破坏所有随从");

    public void init() {
        setPlay(new Play(() -> List.of(ChsUtil.allFollows(this)), 1, false, 2, (choice, targets) -> {
            if (choice == 2) {
                if (ownerPlayer().getPpNum() >= 4) {
                    ownerPlayer().addPp(-4);
                    info.msg(getNameWithOwner() + "额外消耗4PP，破坏所有随从！");
                    ChsUtil.allFollows(this).forEach(this::doom);
                    return;
                }
                info.msg("PP不足4点，" + getNameWithOwner() + "只能破坏选中的随从");
            }
            if (!targets.isEmpty()) doom(targets.get(0));
        }));
    }

    @Override
    public boolean choiceNeedsTarget(int choice) {
        return choice != 2;
    }

    private void doom(GameObj obj) {
        if (!(obj instanceof FollowCard f) || !f.atArea()) return;
        f.removeKeyword("复生");
        f.removeKeyword("重生");
        f.destroyedBy(this);
    }
}
