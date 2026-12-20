package org.example.card.ccg.fairy.amulet;

import lombok.Getter;
import lombok.Setter;
import org.example.card.CardInfo;
import org.example.card.AmuletCard;
import org.example.card.FollowCard;
import org.example.card._derivant.Derivant;
import org.example.constant.EffectTiming;
import org.example.game.Damage;
import org.example.game.Play;
import org.example.system.util.Lists;

import org.example.constant.CardRarity;

@Getter
@Setter
@CardInfo(
    name = "荆棘之森",
    job = "妖精",
    race = {"自然"},
    rarity = CardRarity.SILVER,
    cost = 2,
    mark = """
        战吼：增加2张妖精到手牌
        若此卡在场上，我方全部随从拥有【交战时：对交战对象造成1点伤害】效果
        """
)
public class WoodOfBrambles extends AmuletCard {

    public void init() {
        setCountDown(2);
        setPlay(new Play(()->{
            ownerPlayer().addHand(createCard(Derivant.Fairy.class));
            ownerPlayer().addHand(createCard(Derivant.Fairy.class));
        }));
        // 光环：在场期间我方全部随从（包括之后召唤的）交战时对交战对象造成1点伤害
        addAura(f -> true, EffectTiming.WhenBattle, "交战时：对交战对象造成1点伤害", (follow, obj) -> {
            Damage damage = (Damage) obj;
            if (damage.another(follow) instanceof FollowCard another) {
                info.damageEffect(follow, another, 1);
            }
        });
    }

}
