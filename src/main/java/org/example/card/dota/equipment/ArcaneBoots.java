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

    public transient int addAtk = 0;
    public transient int addHp = 0;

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
