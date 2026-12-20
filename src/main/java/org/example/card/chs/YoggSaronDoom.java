package org.example.card.chs;

import lombok.Getter;
import lombok.Setter;
import org.example.card.Card;
import org.example.card.CardInfo;
import org.example.card.FollowCard;
import org.example.constant.CardRarity;
import org.example.constant.CounterKey;
import org.example.game.Play;
import org.example.system.util.Lists;

import java.util.List;

/** 末日化身尤格-萨隆（r/customhearthstone） */
@Getter
@Setter
@CardInfo(
    name = "末日化身尤格-萨隆",
    job = "中立",
    race = {"古神"},
    rarity = CardRarity.LEGENDARY,
    cost = 10,
    atk = 7,
    hp = 5,
    mark = """
        战吼：随机施放费用总计为X的法术（随机目标，最多15个）
        X为本局你施放过的所有法术的费用总和
        """,
    subMark = "X等于{X}"
)
public class YoggSaronDoom extends FollowCard {

    /** 一次战吼最多施放的法术数，防止超长连锁 */
    public static final int MAX_CASTS = 15;

    @Override
    public String getSubMark() {
        int x = getInfo() == null ? 0 : ownerPlayer().getCount(CounterKey.SPELL_COST_ALL);
        return subMark.replace("{X}", String.valueOf(x));
    }

    public void init() {
        setPlay(new Play(() -> {
            int budget = ownerPlayer().getCount(CounterKey.SPELL_COST_ALL);
            info.msg(getNameWithOwner() + "开始施放总计" + budget + "费的法术！");
            int cast = 0;
            // 尤格死了或者游戏结束就停
            while (budget > 0 && cast < MAX_CASTS && !info.isGameset() && atArea() && getHp() > 0) {
                final int left = budget;
                List<Class<? extends Card>> pool = ChsUtil.spellPool(sp -> sp.getCost() <= left);
                if (pool.isEmpty()) break;
                Card spell = createCard(Lists.randOf(pool));
                budget -= spell.getCost();// 按原费用扣额度；施放时按 0 费，不会再累加 X
                ChsUtil.playRandomly(spell);
                cast++;
            }
            info.msg(getNameWithOwner() + "一共施放了" + cast + "个法术");
        }));
    }
}
