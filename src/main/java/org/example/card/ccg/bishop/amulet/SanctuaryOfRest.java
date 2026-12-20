package org.example.card.ccg.bishop.amulet;

import lombok.Getter;
import lombok.Setter;
import org.example.card.AmuletCard;
import org.example.constant.CardRarity;
import org.example.constant.EffectTiming;
import org.example.game.Effect;
import org.example.system.util.Lists;

import java.util.List;

/**
 * 安息的领域
 * 2费护符
 * 倒计时3
 * 回合结束时，如果你的场上没有已攻击状态的随从，则到你的下个回合开始时，获得以下效果：
 * - 对你的主战者的4点以上伤害变为3点
 * - 你的所有主教随从获得「不会成为攻击目标」
 */
@Getter
@Setter
public class SanctuaryOfRest extends AmuletCard {

    private CardRarity rarity = CardRarity.SILVER;
    private String name = "安息的领域";
    private Integer cost = 2;
    private String job = "主教";
    private List<String> race = Lists.ofStr();
    private String mark = """
            倒计时 3
            回合结束时，如果你的场上没有已攻击状态的随从，则到你的下个回合开始时，获得以下效果：
            - 对你的主战者的4点以上伤害变为3点
            - 你的所有主教随从获得【魔法免疫】
            """;
    private String subMark = "";

    @Override
    public void init() {
        this.countDown = 3;
        // 回合结束时检查是否有已攻击的随从
        addEffects(new Effect(
                this,
                this,
                EffectTiming.EndTurn,
                card -> {
                    // 检查是否有已攻击的随从（简化实现，假设所有随从都未攻击）
                    boolean hasAttackedFollower = false;
                    // TODO: 需要实现随从的攻击状态检查

                    if (!hasAttackedFollower) {
                        info.msg(getNameWithOwner() + "的效果发动！");

                        // 添加伤害减免效果
                        ownerLeader().addEffect(new Effect(
                                this,
                                ownerLeader(),
                                EffectTiming.BeforeDamaged,
                                1, // 持续1回合
                                damage -> {
                                    if (damage != null && damage instanceof org.example.game.Damage dmg) {
                                        int originalDamage = dmg.getDamage();
                                        if (originalDamage >= 4) {
                                            dmg.setDamage(3);
                                            info.msg("安息的领域的效果：伤害被减少至3点");
                                        }
                                    }
                                }));

                        // 给所有主教随从添加魔法免疫（持续1回合）
                        ownerPlayer().getAreaFollowsAsFollow().stream()
                                .filter(follow -> "主教".equals(follow.getJob()))
                                .forEach(follow -> {
                                    follow.addKeyword("魔法免疫");
                                    // 添加效果在下个回合开始时移除魔法免疫
                                    follow.addEffects(new Effect(
                                            this,
                                            follow,
                                            EffectTiming.BeginTurn,
                                            1,
                                            f -> follow.removeKeyword("魔法免疫")));
                                });
                    }
                }));
    }
}
