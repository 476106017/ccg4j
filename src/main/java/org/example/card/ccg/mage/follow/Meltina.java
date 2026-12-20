package org.example.card.ccg.mage.follow;

import lombok.Getter;
import lombok.Setter;
import org.example.card.FollowCard;
import org.example.card.SpellCard;
import org.example.constant.CardRarity;
import org.example.constant.EffectTiming;
import org.example.game.Damage;
import org.example.game.Effect;
import org.example.game.Play;
import org.example.system.util.Lists;

import java.util.List;

@Getter
@Setter
public class Meltina extends FollowCard {
    private CardRarity rarity = CardRarity.LEGENDARY;
    private String name = "万能的奇迹·梅尔缇娜";
    private Integer cost = 3;
    private int atk = 1;
    private int hp = 1;
    private String job = "法师";
    private List<String> race = Lists.ofStr();
    private String mark = """
            战吼：抽取2张卡牌，并使手牌中全部可发动“魔力增幅”的卡牌发动1次“魔力增幅”。
            如果已发动“魔力增幅”5次以上，则对1个随机敌方随从造成3点伤害，并回复自己的PP 2点。
            """;
    private String subMark = "激励：使1个敌方随从消失。增加1张“万能的奇迹·梅尔缇娜”到手牌中，并使其发动2次“魔力增幅”。使这个随从消失。";

    public void init() {
        setMaxHp(getHp());

        // 增幅计数
        addEffects(new Effect(this, this, EffectTiming.Boost, obj -> obj instanceof SpellCard, obj -> {
            count("BOOST");
        }));

        // 战吼
        setPlay(new Play(() -> {
            ownerPlayer().draw(2);
            boostHand();

            if (getCount("BOOST") >= 5) {
                // Random enemy damage
                List<FollowCard> enemyFollows = enemyPlayer().getAreaFollowsAsFollow();
                if (!enemyFollows.isEmpty()) {
                    FollowCard target = Lists.randOf(enemyFollows);
                    new Damage(this, target, 3).apply();
                }
                ownerPlayer().addPp(2);
            }
            // Ignore EP recovery for now as requested
        }));

        // 激励 (Incentive replaces Evolve)
        // Evolve: Banish enemy follower. Add Meltina (Boost 2). Banish self.
        addEffects(new Effect(this, this, EffectTiming.WhenLeaderSkill, obj -> {
            // Need target? Incentive usually auto-targets or random?
            // Evolve in SV requires target selection usually.
            // Here we can use simple logic: Banish random or prompt?
            // Let's use Random to keep it simple for Leader Skill which is often
            // click-button.
            // Or we can try to make it targetable but Leader Skill doesn't support
            // targeting inside the effect execution easily unless pre-defined.
            // We'll stick to Random Enemy Follower banish.

            List<FollowCard> enemyFollows = enemyPlayer().getAreaFollowsAsFollow();
            if (!enemyFollows.isEmpty()) {
                FollowCard target = Lists.randOf(enemyFollows);
                getInfo().exile(target);
            }

            // Create new Meltina, boost it 2 times, add to hand
            try {
                Meltina copy = (Meltina) createCard(Meltina.class);
                copy.count("BOOST", 2); // Pre-set boost count? No, "Spellboost it 2 times".
                // We should actually TRIGGER boost effect on it?
                // But it's not in hand yet (or just added).
                // Usually "Spellboost it" means reduce cost etc.
                // Meltina doesn't have Cost reduction!
                // Wait, does Meltina have cost reduction?
                // Description says "Spellboost it 2 times". Does it imply she gains Boost
                // count?
                // Her effect depends on "If Spellboosted X times".
                // So yes, we increase her internal boost counter.
                copy.count("BOOST", 2);
                ownerPlayer().addHand(copy);
            } catch (Exception e) {
                e.printStackTrace();
            }

            // Banish self
            getInfo().exile(this);
            // Note: Banish self might interrupt further execution? It's fine as last step.
        }));
    }

    private void boostHand() {
        ownerPlayer().getHand().forEach(c -> {
            if (c != this) {
                c.useEffects(EffectTiming.Boost, this);
            }
        });
    }
}
