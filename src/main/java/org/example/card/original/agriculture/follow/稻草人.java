package org.example.card.original.agriculture.follow;

import lombok.Getter;
import lombok.Setter;
import org.example.card.CardInfo;
import org.example.card.FollowCard;
import org.example.card.ccg.nemesis.spell.CalamitysGenesis;
import org.example.constant.EffectTiming;
import org.example.game.Damage;
import org.example.game.Effect;
import org.example.system.util.Lists;

import java.util.List;
import org.example.constant.CardRarity;

@Getter
@Setter
@CardInfo(
    name = "稻草人",
    job = "农业",
    rarity = CardRarity.BRONZE,
    cost = 1,
    atk = 0,
    hp = 1,
    mark = """
        交战时：使交战对象-1/-1
        """
)
public class 稻草人 extends FollowCard {

    public void init() {
        setMaxHp(getHp());
        addEffects(new Effect(this,this, EffectTiming.WhenBattle, obj->{
            Damage damage = (Damage) obj;
            FollowCard another = (FollowCard) damage.another(this);
            another.addStatus(-1,-1);
        }));
    }
}
