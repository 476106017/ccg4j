package org.example.game;

import org.example.card.*;
import org.example.card.ccg.neutral.ThePlayer;
import org.example.card.ccg.shaman.follow.Shiva;
import org.example.system.Database;
import org.example.system.StartInit;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.io.PrintWriter;
import java.io.StringWriter;
import java.util.*;

import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * 全卡冒烟测试：每张卡在一局新游戏里免费、随机目标打出，然后结算、走一遍回合结束/开始，
 * 每一步检查不变量：没有异常；场上没有生命≤0 却还在的随从；场上不超过格数；手牌不超过上限；发现都处理完。
 * 失败的卡汇总成清单一起报告。
 */
class AllCardsSmokeTest {

    @BeforeAll
    static void load() throws Exception {
        new StartInit().run();
    }

    private GameInfo newGame() {
        GameInfo info = new GameInfo("smoke-room");
        List<String> deck = new ArrayList<>();
        for (int i = 0; i < 30; i++) deck.add(Shiva.class.getName());
        PlayerDeck d0 = new PlayerDeck();
        d0.setLeaderClass(ThePlayer.class);
        d0.setActiveDeck(new ArrayList<>(deck));
        PlayerDeck d1 = new PlayerDeck();
        d1.setLeaderClass(ThePlayer.class);
        d1.setActiveDeck(new ArrayList<>(deck));
        info.zeroTurnWithDecks(null, d0, "A", null, d1, "B");
        for (PlayerInfo p : info.getPlayerInfos()) {
            p.setStep(0);
            p.setPpMax(10);
            p.setPpNum(10);
            for (int i = 0; i < 2; i++) p.summon(p.getLeader().createCard(Shiva.class));
            p.getHand().clear();
            for (int i = 0; i < 3; i++) p.getHand().add(p.getLeader().createCard(Shiva.class));
        }
        info.startEffect();
        return info;
    }

    private static String check(GameInfo info, String stage) {
        if (info.isGameset()) return null;
        for (PlayerInfo p : info.getPlayerInfos()) {
            if (p.getStep() != 0) return stage + "：发现没有处理完（step=" + p.getStep() + "）";
            if (p.getArea().size() > p.getAreaMax()) return stage + "：场上" + p.getArea().size() + "张，超过上限" + p.getAreaMax();
            if (p.getHand().size() > 9) return stage + "：手牌" + p.getHand().size() + "张，超过上限";
            for (AreaCard a : p.getArea()) {
                if (a instanceof FollowCard f && f.getHp() <= 0)
                    return stage + "：" + f.getName() + "生命" + f.getHp() + "还在场上";
            }
        }
        return null;
    }

    private static void playRandomly(Card card) {
        PlayerInfo p = card.ownerPlayer();
        card.setCost(0);
        p.getHand().add(card);
        Play play = card.getPlay();
        int choice = 0;
        List<GameObj> targets = new ArrayList<>();
        if (play != null) {
            if (play.choiceNum() > 0) choice = 1;
            if (play.targetNum() > 0 && card.choiceNeedsTarget(choice)) {
                List<List<GameObj>> lists = play.canTargets().get();
                for (int i = 0; i < play.targetNum() && i < lists.size(); i++) {
                    List<GameObj> pool = new ArrayList<>(lists.get(i));
                    pool.removeAll(targets);
                    if (pool.isEmpty()) break;
                    targets.add(pool.get(new Random(card.getName().hashCode() + i).nextInt(pool.size())));
                }
                if (play.targetNum() > 1 && targets.size() < play.targetNum()) return;// 凑不齐多目标，正常对局里也打不出来
            }
        }
        if (card instanceof EquipmentCard && targets.isEmpty()) return;
        card.play(targets, choice);
    }

    @Test
    void everyCardPlaysAndSettlesCleanly() {
        List<String> failures = new ArrayList<>();
        List<Class<? extends Card>> classes = new ArrayList<>(Database.prototypes.keySet());
        classes.sort(Comparator.comparing(Class::getName));
        int played = 0;
        for (Class<? extends Card> cls : classes) {
            if (cls.getName().startsWith("org.example.card.data.")) continue;
            Card proto = Database.prototypes.get(cls);
            String label = proto.getName() + "（" + cls.getSimpleName() + "）";
            GameInfo info = newGame();
            PlayerInfo me = info.getPlayerInfos()[0];
            String stage = "打出";
            try {
                Card card = me.getLeader().createCard(cls);
                playRandomly(card);
                info.startEffect();
                me.autoDiscover();
                String bad = check(info, stage);
                if (bad == null) {
                    stage = "回合结束";
                    info.afterTurn();
                    info.startEffect();
                    me.autoDiscover();
                    bad = check(info, stage);
                }
                if (bad == null) {
                    stage = "对手回合开始";
                    info.getPlayerInfos()[1].getAreaCopy().forEach(a -> a.useEffects(org.example.constant.EffectTiming.BeginTurn));
                    info.startEffect();
                    bad = check(info, stage);
                }
                if (bad != null) failures.add(label + " " + bad);
                played++;
            } catch (RuntimeException e) {
                if ("Game Set".equals(e.getMessage()) || info.isGameset()) { played++; continue; }
                StringWriter sw = new StringWriter();
                e.printStackTrace(new PrintWriter(sw));
                String where = Arrays.stream(sw.toString().split("\n"))
                    .filter(l -> l.contains("org.example") && !l.contains("AllCardsSmokeTest"))
                    .limit(2).map(String::trim).reduce((a, b) -> a + " ← " + b).orElse("");
                failures.add(label + " " + stage + "时异常：" + e + "  @ " + where);
            }
        }
        System.out.println("全卡冒烟：打出 " + played + " 张，问题 " + failures.size() + " 张");
        failures.forEach(f -> System.out.println("  ✗ " + f));
        assertTrue(failures.isEmpty(), "共 " + failures.size() + " 张卡有问题：\n" + String.join("\n", failures));
    }
}
