package org.example.card.original.disease.amulet;


import org.example.game.Aura;
import lombok.Getter;
import lombok.Setter;
import org.example.card.CardInfo;
import org.example.card.AmuletCard;
import org.example.constant.EffectTiming;
import org.example.game.Damage;
import org.example.game.GameObj;
import org.example.system.util.Lists;

import java.util.List;
import org.example.constant.CardRarity;

@Getter
@Setter
@CardInfo(
    name = "反社会人格障碍",
    job = "疾病",
    rarity = CardRarity.GOLD,
    cost = 9,
    mark = """
        场上随从具有【攻击时，受伤时：随机攻击一个目标】
        """
)
public class AntisocialPersonalityDisorder extends AmuletCard {

    public void init() {
        // 光环：在场期间双方场上随从（包括之后召唤的）攻击时、受伤时随机攻击一个目标
        addAura(Aura.Side.BOTH, f -> true, EffectTiming.WhenAttack, "攻击时：随机攻击一个目标", (follow, obj) -> {
            Damage damage = (Damage) obj;
            final List<GameObj> list = info.getTargetableGameObj().stream().filter(p -> p != follow).toList();
            damage.setTo(Lists.randOf(list));
        });
        addAura(Aura.Side.BOTH, f -> true, EffectTiming.AfterDamaged, "受伤时：随机攻击一个目标", (follow, obj) -> {
            final List<GameObj> list = info.getTargetableGameObj().stream().filter(p -> p != follow).toList();
            follow.attack(Lists.randOf(list));
        });
    }
}
