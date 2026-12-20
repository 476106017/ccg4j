package org.example.card.ccg.festival.follow;

import lombok.Getter;
import lombok.Setter;
import org.example.card.CardInfo;
import org.example.card.Card;
import org.example.game.PlayerInfo;
import org.example.game.GameInfo;
import org.example.card.AreaCard;
import org.example.card.FollowCard;
import org.example.constant.EffectTiming;
import org.example.game.Effect;
import org.example.game.GameObj;
import org.example.game.Play;
import org.example.system.util.Lists;

import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;
import org.example.constant.CardRarity;

@Getter
@Setter
@CardInfo(
    name = "盗版之王托尼",
    job = "中立",
    race = {"海盗"},
    rarity = CardRarity.BRONZE,
    cost = 5,
    atk = 4,
    hp = 6,
    mark = """
        交换双方牌库 压轴：抽1张牌
        """
)
public class dbzwtn extends FollowCard {

    /** 各对局当前是否处于“牌库已交换”状态 */
    private static final Map<GameInfo, Boolean> SWAPPED = Collections.synchronizedMap(new WeakHashMap<>());

    public void init() {
        setMaxHp(getHp());
        setHasAura(true);// 持续效果，显示闪电
        // 按状态同步：场上只要有任意一个（未被沉默的）托尼，双方牌库就是交换状态，全部离场才换回。
        // 原来入场换一次、离场再换一次，两个托尼同时在场会互相抵消
        addEffects((new Effect(this,this, EffectTiming.WhenAtArea, obj -> sync(info))));
        addEffects((new Effect(this,this, EffectTiming.WhenNoLongerAtArea, obj -> sync(info))));
        setPlay(new Play(()->{
            if(ownerPlayer().getPpNum()==0){
                ownerPlayer().draw(1);
            }
        }));
    }

    private static void sync(GameInfo info) {
        boolean want = false;
        for (PlayerInfo p : info.getPlayerInfos()) {
            for (AreaCard a : p.getArea()) {
                if (a instanceof dbzwtn t && !t.isSilenced()) { want = true; break; }
            }
        }
        boolean now = SWAPPED.getOrDefault(info, false);
        if (want == now) return;
        PlayerInfo p0 = info.getPlayerInfos()[0], p1 = info.getPlayerInfos()[1];
        List<Card> deck0 = p0.getDeck();
        List<Card> deck1 = p1.getDeck();
        deck0.forEach(GameObj::changeOwner);
        deck1.forEach(GameObj::changeOwner);
        p0.setDeck(deck1);
        p1.setDeck(deck0);
        SWAPPED.put(info, want);
        info.msg(want ? "双方的牌库被盗版之王托尼交换了！" : "双方的牌库换回来了");
    }

}
