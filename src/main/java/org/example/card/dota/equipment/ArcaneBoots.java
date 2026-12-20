package org.example.card.dota.equipment;

import lombok.Getter;
import lombok.Setter;
import org.example.card.CardInfo;
import org.example.card.EquipmentCard;
import org.example.constant.EffectTiming;
import org.example.game.Effect;
import org.example.game.Play;
import org.example.constant.CardRarity;

@Getter
@Setter
@CardInfo(
    name = "秘法鞋",
    job = "dota",
    rarity = CardRarity.BRONZE,
    cost = 3,
    mark = """
        战吼：PP最大值+1
        回合开始时：PP+1
        """
)
public class ArcaneBoots extends EquipmentCard {

    // 数值写进父类字段（原来子类另声明 transient 同名字段，下发给客户端的是父类的 0，手牌里显示 +0）
    { setAddAtk(0); setAddHp(0); }

    public void init() {
        setPlay(new Play(()->ownerPlayer().getAreaFollowsAsGameObj(),true,obj -> {
            int ppMax = ownerPlayer().getPpMax();
            ownerPlayer().setPpMax(ppMax + 1);
        }));
        addEffects(new Effect(this,this, EffectTiming.BeginTurn,()->{
            int ppNum = ownerPlayer().getPpNum();
            ownerPlayer().setPpNum(ppNum + 1);
        }));
    }
}
