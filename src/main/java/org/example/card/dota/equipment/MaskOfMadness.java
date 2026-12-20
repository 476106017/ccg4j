package org.example.card.dota.equipment;

import lombok.Getter;
import lombok.Setter;
import org.example.card.CardInfo;
import org.example.card.EquipmentCard;
import org.example.constant.EffectTiming;
import org.example.game.Damage;
import org.example.game.Effect;
import org.example.game.Play;
import org.example.constant.CardRarity;

@Getter
@Setter
@CardInfo(
    name = "疯狂面具",
    job = "dota",
    rarity = CardRarity.BRONZE,
    cost = 2,
    mark = """
        战吼：装备对象受到2倍的伤害
        """
)
public class MaskOfMadness extends EquipmentCard {

    // 数值写进父类字段（原来子类另声明 transient 同名字段，下发给客户端的是父类的 0，手牌里显示 +0）
    { setAddAtk(0); setAddHp(0); }

    public void init() {
        getKeywords().add("自愈");
        setPlay(new Play(
            ()->ownerPlayer().getAreaFollowsAsGameObj(),true,
            gameObj -> {
                gameObj.addEffects(new Effect(this,gameObj,EffectTiming.AfterDamaged,obj->{
                    Damage damage = (Damage) obj;
                    damage.setDamage(damage.getDamage() * 2);
                    info.msg(damage.getTo().getName() + "遭受的伤害变成了2倍（"+damage.getDamage()+"点）！");
                }));
            }));
    }
}
