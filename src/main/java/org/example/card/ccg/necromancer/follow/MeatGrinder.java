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
    name = "绞肉机",
    job = "死灵术士",
    rarity = CardRarity.BRONZE,
    cost = 3,
    atk = 3,
    hp = 4,
    mark = """
        战吼：葬送牌库中随机1个随从，墓地+2
        """
)
public class MeatGrinder extends FollowCard {

    public void init() {
        setMaxHp(getHp());
        setPlay(new Play(()->{
            FollowCard deckRandomFollow = ownerPlayer().getDeckRandomFollow();
            if(deckRandomFollow!=null && !ownerPlayer().burial(deckRandomFollow)){
                // 场上满了葬送不了：直接绞碎送进墓地（同样亮出来给双方看）
                deckRandomFollow.removeWhenNotAtArea();
                info.msg(ownerPlayer().getName() + "正在葬送：" + deckRandomFollow.getName() + "（场上已满，直接送入墓地）");
                ownerPlayer().addGraveyard(deckRandomFollow);
            }
            ownerPlayer().countToGraveyard(2);
        }));
    }
}
