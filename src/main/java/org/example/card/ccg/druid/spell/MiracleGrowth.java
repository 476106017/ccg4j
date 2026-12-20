package org.example.card.ccg.druid.spell;

import lombok.Getter;
import lombok.Setter;
import org.example.card.CardInfo;
import org.example.card.Card;
import org.example.card.FollowCard;
import org.example.card.SpellCard;
import org.example.constant.EffectTiming;
import org.example.game.Effect;
import org.example.game.Play;
import org.example.system.util.Lists;

import java.util.List;
import org.example.constant.CardRarity;

@Getter
@Setter
@CardInfo(
    name = "奇迹生长",
    job = "德鲁伊",
    race = {"自然"},
    rarity = CardRarity.GOLD,
    cost = 8,
    mark = """
        抽三张牌。召唤一个属性值等同于你的手牌数量并具有守护的植物。
        """
)
public class MiracleGrowth extends SpellCard {

    public void init() {
        setPlay(new Play(()->{
            ownerPlayer().draw(3);
            final int size = ownerPlayer().getHand().size();
            ownerPlayer().summon(createCard(KelpCreeper.class,size,size));
        }));
    }

    @Getter
    @Setter
    @CardInfo(name = "海藻爬行者", job = "德鲁伊", race = {"植物"}, rarity = CardRarity.BRONZE, cost = 1, atk = 1, hp = 1)
    public static class KelpCreeper extends FollowCard {

        public void init() {
            setMaxHp(getHp());
            getKeywords().add("守护");
        }
    }
}
