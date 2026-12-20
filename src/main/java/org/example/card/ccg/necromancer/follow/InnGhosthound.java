package org.example.card.ccg.necromancer.follow;

import lombok.Getter;
import lombok.Setter;
import org.example.card.CardInfo;
import org.example.card.FollowCard;
import org.example.game.Play;
import org.example.system.util.Lists;

import java.util.List;
import org.example.constant.CardRarity;

@Getter
@Setter
@CardInfo(
    name = "旅馆的幽灵犬",
    job = "死灵术士",
    rarity = CardRarity.BRONZE,
    cost = 1,
    atk = 1,
    hp = 1,
    mark = """
        战吼：如果葬送发动，则抽一张卡
        """
)
public class InnGhosthound extends FollowCard {

    public void init() {
        setMaxHp(getHp());
        setPlay(new Play(()->ownerPlayer().getHandAsGameObjBy(card -> card instanceof FollowCard),
            false,
            obj->{
                if(obj==null || !ownerPlayer().burial((FollowCard) obj))return;
                ownerPlayer().draw(1);
        }));
    }
}
