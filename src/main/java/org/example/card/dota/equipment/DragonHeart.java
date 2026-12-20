package org.example.card.dota.equipment;

import lombok.Getter;
import lombok.Setter;
import org.example.card.CardInfo;
import org.example.card.EquipmentCard;
import org.example.card.FollowCard;
import org.example.constant.EffectTiming;
import org.example.game.Effect;
import org.example.game.Play;

import static org.example.constant.CounterKey.PLAY_NUM;
import org.example.constant.CardRarity;

@Getter
@Setter
@CardInfo(
    name = "魔龙之心",
    job = "dota",
    rarity = CardRarity.BRONZE,
    cost = 4,
    mark = """
        战吼：装备对象获得【在己方回合结束时，回复X点生命（X是本回合使用的卡牌数）】
        """,
    subMark = "X等于{}"
)
public class DragonHeart extends EquipmentCard {

    public transient int addAtk = 0;
    public transient int addHp = 6;

    public String getSubMark() {
        return subMark.replaceAll("\\{}", ownerPlayer().getCount(PLAY_NUM)+"");
    }

    public void init() {
        setPlay(new Play(
            ()->ownerPlayer().getAreaFollowsAsGameObj(),true,
            gameObj -> {
                gameObj.addEffects(new Effect(this,gameObj,EffectTiming.EndTurn,()->{
                    FollowCard followCard = (FollowCard) gameObj;
                    followCard.heal(followCard.ownerPlayer().getCount(PLAY_NUM));
                }));
            }));
    }
}
