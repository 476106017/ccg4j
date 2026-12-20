package org.example.card.chs;

import lombok.Getter;
import lombok.Setter;
import org.example.card.CardInfo;
import org.example.card.AmuletCard;
import org.example.card.AreaCard;
import org.example.card.FollowCard;
import org.example.constant.CardRarity;
import org.example.constant.EffectTiming;
import org.example.game.Effect;
import org.example.game.GameObj;
import org.example.game.Play;
import org.example.system.util.Lists;

import java.util.List;

/** 真的没法玩（r/customhearthstone，原为奥秘，这里改成护符） */
@Getter
@Setter
@CardInfo(
    name = "真的没法玩",
    job = "中立",
    rarity = CardRarity.GOLD,
    cost = 2,
    mark = """
        对手召唤攻击力7以上的随从时：将1张费用为1的王牌猎人加入你的手牌，然后破坏此护符
        """
)
public class LiterallyUnplayable extends AmuletCard {

    public void init() {
        addEffects(new Effect(this, this, EffectTiming.WhenEnemySummon, obj -> {
            if (!atArea()) return;
            @SuppressWarnings("unchecked")
            List<AreaCard> summoned = (List<AreaCard>) obj;
            boolean big = summoned.stream().anyMatch(c -> c instanceof FollowCard f && f.getAtk() >= 7);
            if (!big) return;
            AceHunter ace = createCard(AceHunter.class);
            ace.setCost(1);
            info.msg(getNameWithOwner() + "：好大一只……可惜真的没法玩");
            ownerPlayer().addHand(ace);
            death();
        }));
    }

    @Getter
    @Setter
    @CardInfo(
        name = "王牌猎人",
        job = "中立",
        rarity = CardRarity.GOLD,
        cost = 3,
        atk = 4,
        hp = 2,
        mark = """
            战吼：破坏1个攻击力7以上的随从
            """
    )
    public static class AceHunter extends FollowCard {

        public void init() {
            setMaxHp(getHp());
            setPlay(new Play(() -> ChsUtil.allFollows(this).stream()
                .filter(o -> o instanceof FollowCard f && f.getAtk() >= 7).toList(),
                false, (GameObj obj) -> {
                    if (obj instanceof FollowCard f) f.destroyedBy(this);
                }));
        }
    }
}
