package org.example.card.chs;

import lombok.Getter;
import lombok.Setter;
import org.example.card.Card;
import org.example.card.CardInfo;
import org.example.card.FollowCard;
import org.example.card.SpellCard;
import org.example.constant.CardRarity;
import org.example.game.GameObj;
import org.example.game.Play;

import java.util.ArrayList;
import java.util.List;

/** 火焰试炼（r/customhearthstone） */
@Getter
@Setter
@CardInfo(
    name = "火焰试炼",
    job = "法师",
    race = {"火焰"},
    rarity = CardRarity.GOLD,
    cost = 5,
    mark = """
        选择一个随从，对其随机施放5个火焰法术
        如果它依然存活，使其获得+10/+10
        """
)
public class TrialByFire extends SpellCard {

    public static final int CASTS = 5;

    public void init() {
        setPlay(new Play(() -> info.getAreaFollowsAsGameObj(), true, obj -> {
            if (!(obj instanceof FollowCard target)) return;
            info.msg(target.getNameWithOwner() + "接受火焰试炼！");
            for (int i = 0; i < CASTS && target.atArea() && !info.isGameset(); i++) {
                Card spell = pickFireSpellFor(target);
                if (spell == null) {
                    info.msg("没有能指定" + target.getName() + "的火焰法术了");
                    break;
                }
                info.msg("火焰试炼第" + (i + 1) + "发：" + spell.getName());
                castAt(spell, target);
            }
            if (target.atArea() && target.getHp() > 0) {
                info.msg(target.getNameWithOwner() + "通过了火焰试炼，获得+10/+10！");
                target.addStatus(10, 10);
            }
        }));
    }

    /** 随机挑一个能指定 target 的火焰法术（我方施放；不含本卡、隐藏卡、衍生物） */
    private Card pickFireSpellFor(FollowCard target) {
        List<Class<? extends Card>> pool = new ArrayList<>(ChsUtil.spellPool(sp ->
            sp.getRace().contains("火焰") && !(sp instanceof TrialByFire)));
        java.util.Collections.shuffle(pool);
        for (Class<? extends Card> cls : pool) {
            Card spell = createCard(cls);
            if (spell.getPlay() == null || spell.getPlay().targetNum() <= 0) continue;
            List<List<GameObj>> lists = spell.getPlay().canTargets().get();
            if (!lists.isEmpty() && lists.getFirst().contains(target)) return spell;
        }
        return null;
    }

    private void castAt(Card spell, FollowCard target) {
        spell.setCost(0);
        int discoverMax = ownerPlayer().getDiscoverMax();
        ownerPlayer().setDiscoverMax(1);
        try {
            spell.play(new ArrayList<>(List.of(target)), 0);
        } finally {
            ownerPlayer().setDiscoverMax(discoverMax);
        }
        if (ownerPlayer().getStep() > 0) ownerPlayer().autoDiscover();
    }
}
