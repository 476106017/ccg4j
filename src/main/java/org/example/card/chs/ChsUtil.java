package org.example.card.chs;

import org.example.card.Card;
import org.example.card.FollowCard;
import org.example.game.GameObj;
import org.example.system.Database;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Predicate;

/** 自制卡共用的小工具 */
final class ChsUtil {
    private ChsUtil() {}

    /** 双方场上的全部随从 */
    static List<GameObj> allFollows(Card self) {
        List<GameObj> list = new ArrayList<>(self.enemyPlayer().getAreaFollowsAsGameObj());
        list.addAll(self.ownerPlayer().getAreaFollowsAsGameObj());
        return list;
    }

    /** 可收集随从的原型（不含衍生物），按条件筛选 */
    static List<Class<? extends Card>> followPool(Predicate<FollowCard> p) {
        List<Class<? extends Card>> out = new ArrayList<>();
        for (Card c : Database.prototypes.values()) {
            if (!(c instanceof FollowCard f)) continue;
            Class<? extends Card> cls = c.getClass();
            if (cls.getName().contains("._derivant.") || cls.getEnclosingClass() != null || c.isHidden()) continue;
            if (p.test(f)) out.add(cls);
        }
        return out;
    }

    /** 以 owner 的阵营创建一张卡（owner 可能是对手的随从） */
    static Card createFor(Card self, GameObj owner, Class<? extends Card> cls) {
        return owner.getOwner() == self.getOwner() ? self.createCard(cls) : self.createEnemyCard(cls);
    }
}
