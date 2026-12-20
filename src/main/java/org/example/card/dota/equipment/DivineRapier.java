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
    name = "圣剑",
    job = "dota",
    rarity = CardRarity.BRONZE,
    cost = 10,
    mark = """
        圣剑在法师之战中，由神亲自交予反叛军之手
        """
)
public class DivineRapier extends EquipmentCard {

    // 数值写进父类字段（原来子类另声明 transient 同名字段，下发给客户端的是父类的 0，手牌里显示 +0）
    { setAddAtk(30); setAddHp(0); }

    public void init() {
        getKeywords().add("死亡掉落");
        setPlay(new Play(()->ownerPlayer().getAreaFollowsAsGameObj()));
    }
}
