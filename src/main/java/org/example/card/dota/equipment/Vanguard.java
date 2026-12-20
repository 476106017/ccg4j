package org.example.card.dota.equipment;

import lombok.Getter;
import lombok.Setter;
import org.example.card.CardInfo;
import org.example.card.EquipmentCard;
import org.example.game.Play;
import org.example.constant.CardRarity;

@Getter
@Setter
@CardInfo(
    name = "先锋盾",
    job = "dota",
    rarity = CardRarity.BRONZE,
    cost = 3,
    mark = """
        
        """
)
public class Vanguard extends EquipmentCard {

    // 数值写进父类字段（原来子类另声明 transient 同名字段，下发给客户端的是父类的 0，手牌里显示 +0）
    { setAddAtk(0); setAddHp(2); }

    public void init() {
        getKeywords().add("护甲");
        getKeywords().add("护甲");
        setPlay(new Play(()->ownerPlayer().getAreaFollowsAsGameObj()));
    }
}
