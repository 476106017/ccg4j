package org.example.card.chs;

import org.example.card.Card;
import org.example.card.FollowCard;
import org.example.card.SpellCard;
import org.example.game.GameObj;
import org.example.game.Play;
import org.example.game.PlayerInfo;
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

    /** 可以被随机施放的法术原型：不含衍生物、内部类、隐藏卡、0 费法术和“游戏规则”类 */
    static List<Class<? extends Card>> spellPool(Predicate<SpellCard> p) {
        List<Class<? extends Card>> out = new ArrayList<>();
        for (Card c : Database.prototypes.values()) {
            if (!(c instanceof SpellCard sp)) continue;
            Class<? extends Card> cls = c.getClass();
            if (cls.getName().contains("._derivant.") || cls.getEnclosingClass() != null || c.isHidden()) continue;
            if (c.getCost() <= 0 || "游戏规则".equals(c.getJob())) continue;
            if (p.test(sp)) out.add(cls);
        }
        return out;
    }

    /**
     * 免费、随机目标地使用一张卡：随从/护符召唤上场（发动战吼），法术施放，装备随机装备给一个随从。
     * 抉择随机选；期间的发现效果自动随机选，不弹窗。
     */
    static void playRandomly(Card card) {
        PlayerInfo p = card.ownerPlayer();
        card.setCost(0);
        Play play = card.getPlay();
        int choice = 0;
        List<GameObj> targets = new ArrayList<>();
        if (play != null) {
            if (play.choiceNum() > 0) choice = 1 + (int) (Math.random() * play.choiceNum());
            if (play.targetNum() > 0 && card.choiceNeedsTarget(choice)) {
                List<List<GameObj>> lists = play.canTargets().get();
                for (int i = 0; i < play.targetNum() && !lists.isEmpty(); i++) {
                    List<GameObj> pool = new ArrayList<>(lists.get(Math.min(i, lists.size() - 1)));
                    pool.removeAll(targets);
                    if (pool.isEmpty()) break;
                    targets.add(pool.get((int) (Math.random() * pool.size())));
                }
                // 多目标的卡凑不齐目标（如献祭召唤缺手牌目标）就不施放，免得效果按下标取目标时越界
                if (play.targetNum() > 1 && targets.size() < play.targetNum()) {
                    p.getInfo().msg(card.getName() + "凑不齐目标，没有施放");
                    return;
                }
            }
        }
        int discoverMax = p.getDiscoverMax();
        p.setDiscoverMax(1);
        try {
            card.play(targets, choice);
        } finally {
            p.setDiscoverMax(discoverMax);
        }
        if (p.getStep() > 0) p.autoDiscover();
    }
}
