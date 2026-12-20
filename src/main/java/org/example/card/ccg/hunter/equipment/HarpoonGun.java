package org.example.card.ccg.hunter.equipment;

import lombok.Getter;
import lombok.Setter;
import org.example.card.CardInfo;
import org.example.card.Card;
import org.example.card.EquipmentCard;
import org.example.constant.EffectTiming;
import org.example.game.Effect;
import org.example.game.Play;

import java.util.List;
import org.example.constant.CardRarity;

@Getter
@Setter
@CardInfo(
    name = "鱼叉炮",
    job = "猎人",
    rarity = CardRarity.BRONZE,
    cost = 3,
    mark = """
        攻击时：检查牌堆底部的牌并放到顶部，如果是野兽卡，则费用-2
        """
)
public class HarpoonGun extends EquipmentCard {

    // 数值写进父类字段（原来子类另声明 transient 同名字段，下发给客户端的是父类的 0，手牌里显示 +0）
    { setAddAtk(3); setAddHp(0); }

    public void init() {
        setCountdown(2);
        setPlay(new Play(()->ownerPlayer().getAreaFollowsAsGameObj()));
        addEffects(new Effect(this,this, EffectTiming.WhenAttack,()->{
            List<Card> deck = ownerPlayer().getDeck();
            if(deck.isEmpty())return;

            Card card = deck.remove(deck.size() - 1);
            deck.add(0, card);
            if(card.hasRace("野兽"))
                card.addCost(-2);
        }));
    }
}
