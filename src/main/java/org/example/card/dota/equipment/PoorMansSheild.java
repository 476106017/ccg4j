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
    name = "穷鬼盾",
    job = "dota",
    rarity = CardRarity.BRONZE,
    cost = 1,
    mark = """
        
        """
)
public class PoorMansSheild extends EquipmentCard {

    public transient int addAtk = 0;
    public transient int addHp = 0;

    public void init() {
        getKeywords().add("护甲");
        setPlay(new Play(()->ownerPlayer().getAreaFollowsAsGameObj()));
    }
}
