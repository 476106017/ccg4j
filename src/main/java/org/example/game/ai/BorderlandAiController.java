package org.example.game.ai;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.example.card.AmuletCard;
import org.example.card.AreaCard;
import org.example.card.Card;
import org.example.card.EquipmentCard;
import org.example.card.FollowCard;
import org.example.game.GameInfo;
import org.example.game.GameObj;
import org.example.game.Leader;
import org.example.game.Play;
import org.example.game.PlayerInfo;
import org.example.system.util.Lists;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.Set;
import java.util.List;
import java.util.Objects;
import java.util.concurrent.ThreadLocalRandom;

@Slf4j
@RequiredArgsConstructor
public class BorderlandAiController implements AiController {

    private static final String KEYWORD_FREEZE = "\u51bb\u7ed3";
    private static final String KEYWORD_DISARM = "\u7f34\u68b0";
    private static final String KEYWORD_STUN = "\u7729\u6655";
    private static final String KEYWORD_RUSH = "\u7a81\u8fdb";
    private static final String KEYWORD_STORM = "\u75be\u9a70";
    private static final String KEYWORD_GUARD = "\u5b88\u62a4";
    private static final String KEYWORD_IGNORE_GUARD = "\u65e0\u89c6\u5b88\u62a4";

    /** 场上护符最多几张：护符多了占格子又不能攻击，容易把自己卡死 */
    static final int MAX_AMULETS = 3;
    /** 0 攻随从的上限最多到几张 */
    static final int MAX_ZERO_ATK = 3;

    private final String aiName;

    /** 每个回合开始时由 AiRegistry 调用；只有当前回合玩家是 AI 时才行动 */
    @Override
    public void onTurnStart(GameInfo info) {
        PlayerInfo current = info.thisPlayer();
        if (current == null || !current.isAiControlled()) {
            return;
        }
        log.debug("[{}] start turn {}", aiName, info.getTurn());
        takeTurn(current);
    }

    /**
     * AI 的一个完整回合：反复执行“出一张牌 → 用主战者技能 → 攻击一次”，直到什么都做不了，然后结束回合。
     * <p>
     * 注意：本方法在 GameInfo.startTurn 的调用链里同步执行，调用方已持有对局锁，
     * 期间的 sleep 只是为了让玩家看清 AI 的每一步操作。
     * 每张手牌每回合最多尝试一次（attempted），避免“打出失败/灵魂绑定回手”的牌被反复尝试，
     * 原来这种情况会循环到 50 次上限，每次还 sleep 1 秒，可能直接拖到回合超时。
     */
    private void takeTurn(PlayerInfo ai) {
        GameInfo info = ai.getInfo();
        ai.autoDiscover();
        info.pushInfo();
        sleep(800);

        Set<Card> attempted = new HashSet<>();
        int safety = 0;
        while (safety++ < 50 && !info.isGameset()) {
            if (ai.getStep() > 0) {
                ai.autoDiscover();
                continue;
            }
            if (playOneCard(ai, attempted)) {
                sleep(1000);
                continue;
            }
            if (useLeaderSkill(ai)) {
                sleep(1000);
                continue;
            }
            if (attackOnce(ai)) {
                sleep(800);
                continue;
            }
            break;
        }

        ai.autoDiscover();
        info.pushInfo();
        sleep(500);
        info.endTurnOfCommand();
    }

    private void sleep(long millis) {
        try {
            Thread.sleep(millis);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            log.warn("AI sleep interrupted", e);
        }
    }

    private boolean playOneCard(PlayerInfo ai, Set<Card> attempted) {
        List<Card> hand = new ArrayList<>(ai.getHand());
        for (Card card : hand) {
            if (attempted.contains(card)) {
                continue;
            }
            if (card.getCost() != null && card.getCost() > ai.getPpNum()) {
                continue;
            }
            if (card instanceof AreaCard areaCard && !(areaCard instanceof EquipmentCard)
                && ai.getArea().size() >= ai.getAreaMax()) {
                continue;
            }
            if (wouldClogBoard(ai, card)) {
                continue;
            }
            Play play = card.getPlay();
            List<GameObj> targets = resolveTargets(play);
            if (targets == null) {
                continue;
            }
            int choice = resolveChoice(play);
            attempted.add(card);
            int playedBefore = ai.getPlayedCard().size();
            try {
                card.play(targets, choice);
            } catch (RuntimeException e) {
                if ("Game Set".equals(e.getMessage())) throw e;
                log.debug("AI failed to play {}", card.getName(), e);
                continue;
            }
            // card.play 在受限制/PP不足等情况下只会发一条提示然后 return，不会抛异常，
            // 原来这里一律当作“出牌成功”。现在以“本回合已出牌列表是否增加”判断是否真的打出
            if (ai.getPlayedCard().size() > playedBefore) {
                ai.autoDiscover();
                ai.getInfo().pushInfo();
                return true;
            }
        }
        return false;
    }

    /**
     * 防止卡场：护符不超过 {@link #MAX_AMULETS} 张；0 攻随从的数量上限看对方的威胁（{@link #zeroAtkLimit}）。
     */
    static boolean wouldClogBoard(PlayerInfo ai, Card card) {
        if (card instanceof AmuletCard) {
            long amulets = ai.getArea().stream().filter(c -> c instanceof AmuletCard).count();
            return amulets >= MAX_AMULETS;
        }
        if (card instanceof FollowCard f && f.getAtk() <= 0) {
            long zeros = ai.getArea().stream().filter(c -> c instanceof FollowCard x && x.getAtk() <= 0).count();
            PlayerInfo enemy = ai.getEnemy();
            return zeros >= zeroAtkLimit(enemy == null ? List.of() : enemy.getArea());
        }
        return false;
    }

    /**
     * 0 攻随从只有在对方有威胁时才值得多放（挡伤害）。威胁 = 对方场上随从攻击力之和；
     * 对方有守护时只看守护随从的攻击力：守护攻击力低时，其他随从攻击力再高也不算威胁（局面需要的是能打穿守护的随从，不是墙）。
     * 威胁 0 → 0 张；1~3 → 1 张；4~7 → 2 张；8 以上 → 3 张。
     */
    static int zeroAtkLimit(List<? extends AreaCard> enemyArea) {
        List<FollowCard> follows = enemyArea.stream()
            .filter(c -> c instanceof FollowCard).map(c -> (FollowCard) c).toList();
        List<FollowCard> guards = follows.stream().filter(f -> f.hasKeyword(KEYWORD_GUARD)).toList();
        List<FollowCard> counted = guards.isEmpty() ? follows : guards;
        int threat = counted.stream().mapToInt(f -> Math.max(0, f.getAtk())).sum();
        if (threat <= 0) return 0;
        return Math.min(MAX_ZERO_ATK, 1 + threat / 4);
    }

    private List<GameObj> resolveTargets(Play play) {
        if (play == null || play.targetNum() == 0) {
            return new ArrayList<>();
        }
        List<List<GameObj>> options = play.canTargets().get();
        if (options.isEmpty()) {
            return new ArrayList<>();
        }
        List<GameObj> result = new ArrayList<>();
        for (List<GameObj> group : options) {
            GameObj pick = Lists.randOf(group);
            if (pick == null && play.mustTarget()) {
                return null;
            }
            if (pick != null) {
                result.add(pick);
            }
        }
        if (play.mustTarget() && result.size() < play.targetNum()) {
            return null;
        }
        return result;
    }

    private int resolveChoice(Play play) {
        if (play == null || play.choiceNum() <= 0) {
            return 0;
        }
        return ThreadLocalRandom.current().nextInt(play.choiceNum()) + 1;
    }

    private boolean useLeaderSkill(PlayerInfo ai) {
        Leader leader = ai.getLeader();
        if (leader == null || !leader.isCanUseSkill() || leader.getSkillCost() > ai.getPpNum()) {
            return false;
        }
        try {
            if (leader.isNeedTarget()) {
                List<GameObj> targets = leader.skillTargets();
                if (targets.isEmpty()) {
                    return false;
                }
                GameObj target = targets.get(ThreadLocalRandom.current().nextInt(targets.size()));
                leader.skill(target);
            } else {
                leader.skill(null);
            }
            ai.autoDiscover();
            ai.getInfo().pushInfo();
            return true;
        } catch (Exception e) {
            log.debug("AI failed to use leader skill", e);
            return false;
        }
    }

    private boolean attackOnce(PlayerInfo ai) {
        // 【反战之战】：主战者带着“随从攻击时：输掉游戏”时绝不攻击（实测 AI 因此第 2 回合自杀）
        boolean attackLoses = ai.getLeader().getEffectsWhen(org.example.constant.EffectTiming.WhenAttack).stream()
            .anyMatch(e -> e.getParent() instanceof org.example.card.ccg.neutral.spell.PacifistsWar);
        if (attackLoses) {
            return false;
        }
        List<AreaCard> area = new ArrayList<>(ai.getArea());
        for (AreaCard areaCard : area) {
            if (!(areaCard instanceof FollowCard follow)) {
                continue;
            }
            if (!canAttackNow(follow)) {
                continue;
            }
            GameObj target = chooseAttackTarget(follow);
            if (target == null) {
                continue;
            }
            try {
                follow.attack(target);
                return true;
            } catch (Exception e) {
                log.debug("AI attack failed", e);
            }
        }
        return false;
    }

    private boolean canAttackNow(FollowCard follow) {
        if (follow.hasKeyword(KEYWORD_FREEZE)
            || follow.hasKeyword(KEYWORD_DISARM)
            || follow.hasKeyword(KEYWORD_STUN)) {
            return false;
        }
        if (follow.getTurnAttack() >= follow.getTurnAttackMax()) {
            return false;
        }
        return !(follow.getTurnAge() == 0
            && !follow.hasKeyword(KEYWORD_RUSH)
            && !follow.hasKeyword(KEYWORD_STORM));
    }

    private GameObj chooseAttackTarget(FollowCard follow) {
        PlayerInfo enemy = follow.ownerPlayer().getEnemy();
        if (enemy == null) {
            return null;
        }
        List<FollowCard> guards = enemy.getArea().stream()
            .filter(areaCard -> areaCard instanceof FollowCard)
            .map(areaCard -> (FollowCard) areaCard)
            .filter(f -> f.hasKeyword(KEYWORD_GUARD))
            .toList();
        boolean ignoreGuard = follow.hasKeyword(KEYWORD_IGNORE_GUARD);
        if (!guards.isEmpty() && !ignoreGuard) {
            // 有守护必须先打守护：优先选能打死的
            return bestTrade(follow, guards, true);
        }
        List<FollowCard> followers = enemy.getArea().stream()
            .filter(areaCard -> areaCard instanceof FollowCard)
            .map(areaCard -> (FollowCard) areaCard)
            .toList();
        // 能打脸的条件只看入场回合规则（突进不能打脸、疾驰可以）。
        // 原来“无视守护”也会被当成能打脸，导致突进+无视守护的随从在入场回合直接攻击主战者
        boolean canFace = canStrikeLeader(follow);
        if (canFace) {
            // 场攻足够斩杀时直接打脸
            if (totalFaceDamage(follow.ownerPlayer()) >= enemy.getHp()) {
                return enemy.getLeader();
            }
            // 有“打得死且自己不死”的好交换就先解场，否则打脸
            FollowCard trade = bestTrade(follow, followers, false);
            return trade != null ? trade : enemy.getLeader();
        }
        // 只能打随从（突进）：选最划算的；实在没有好交换也随便打一个，总比不动强
        return bestTrade(follow, followers, true);
    }

    /**
     * 在候选随从里选择攻击目标。
     * 优先：能打死对方且自己存活 → 能打死对方（按对方攻击力从高到低）；
     * forced=true 时若都打不死，则选攻击力最高的去换血，否则返回 null。
     */
    private FollowCard bestTrade(FollowCard attacker, List<FollowCard> candidates, boolean forced) {
        if (candidates.isEmpty()) {
            return null;
        }
        int atk = attacker.getAtk();
        int hp = attacker.getHp();
        FollowCard best = null;
        int bestScore = Integer.MIN_VALUE;
        for (FollowCard target : candidates) {
            boolean kills = atk >= target.getHp();
            boolean survives = target.getAtk() < hp;
            int score;
            if (kills && survives) {
                score = 1000 + target.getAtk() * 10 + target.getHp();
            } else if (kills) {
                score = 500 + target.getAtk() * 10 - attacker.getAtk();
            } else if (forced) {
                score = target.getAtk();
            } else {
                continue;
            }
            if (score > bestScore) {
                bestScore = score;
                best = target;
            }
        }
        return best;
    }

    /** 估算本回合还能打到脸上的总伤害（只算能打脸的随从） */
    private int totalFaceDamage(PlayerInfo ai) {
        int sum = 0;
        for (AreaCard areaCard : ai.getArea()) {
            if (areaCard instanceof FollowCard f && canAttackNow(f) && canStrikeLeader(f)) {
                sum += f.getAtk() * Math.max(1, f.getTurnAttackMax() - f.getTurnAttack());
            }
        }
        return sum;
    }

    private boolean canStrikeLeader(FollowCard follow) {
        return follow.getTurnAge() > 0 || follow.hasKeyword(KEYWORD_STORM);
    }
}
