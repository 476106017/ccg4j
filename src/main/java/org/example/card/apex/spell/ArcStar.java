package org.example.card.apex.spell;

import lombok.Getter;
import lombok.Setter;
import org.example.card.CardInfo;
import org.example.card.AmuletCard;
import org.example.card.SpellCard;
import org.example.game.GameObj;
import org.example.game.Play;
import org.example.system.util.Lists;

import java.util.ArrayList;
import java.util.List;
import org.example.constant.CardRarity;

@Getter
@Setter
@CardInfo(
    name = "电弧星",
    job = "APEX",
    rarity = CardRarity.BRONZE,
    cost = 3,
    mark = """
        造成1点伤害
        """
)
public class ArcStar extends SpellCard {

    public int target = 1;
    public void init() {
        getKeywords().add("速攻");
        setPlay(new Play(()->{
            List<GameObj> targetable = new ArrayList<>();
            targetable.add(enemyPlayer().getLeader());
            targetable.addAll(info.getAreaFollowsAsGameObj());
            targetable.add(ownerPlayer().getLeader());
            return targetable;
        },
            true,
            target-> info.damageEffect(this, target, 1)
        ));
    }

}
