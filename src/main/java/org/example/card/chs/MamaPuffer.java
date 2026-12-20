package org.example.card.chs;

import lombok.Getter;
import lombok.Setter;
import org.example.card.CardInfo;
import org.example.card.FollowCard;
import org.example.constant.CardRarity;
import org.example.constant.EffectTiming;
import org.example.game.Effect;

/** 河豚妈妈（r/customhearthstone） */
@Getter
@Setter
@CardInfo(
    name = "河豚妈妈",
    job = "中立",
    race = {"野兽"},
    rarity = CardRarity.SILVER,
    cost = 3,
    atk = 1,
    hp = 1,
    mark = """
        被敌方指定为目标时：攻击力和生命值膨胀至5倍，直到回合结束（同一回合不叠加）
        """
)
public class MamaPuffer extends FollowCard {

    /** 本次膨胀加上的攻击力 / 生命上限，回合结束时减回去 */
    private int puffAtk = 0;
    private int puffHp = 0;

    private boolean puffed() {
        return puffAtk > 0 || puffHp > 0;
    }

    public void init() {
        addEffects(new Effect(this, this, EffectTiming.WhenTargeted, obj -> {
            if (puffed()) return;// 同一回合不叠加
            puffAtk = getAtk() * 4;
            puffHp = getMaxHp() * 4;
            info.msg(getNameWithOwner() + "被指定后气鼓鼓地膨胀起来！");
            addStatus(puffAtk, puffHp);
        }));
        addEffects(new Effect(this, this, EffectTiming.EndTurn, obj -> deflate()));
        addEffects(new Effect(this, this, EffectTiming.EnemyEndTurn, obj -> deflate()));
    }

    /** 变回原样：减掉加上的攻击力和生命上限，当前生命不超过新的上限（受的伤不会额外致死） */
    private void deflate() {
        if (!puffed()) return;
        setAtk(Math.max(0, getAtk() - puffAtk));
        setMaxHp(Math.max(1, getMaxHp() - puffHp));
        setHp(Math.min(getHp(), getMaxHp()));
        puffAtk = 0;
        puffHp = 0;
        info.msg(getNameWithOwner() + "瘪回去了（" + getAtk() + "/" + getHp() + "）");
    }
}
