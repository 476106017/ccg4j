package org.example.card._derivant;

import lombok.Getter;
import lombok.Setter;
import org.example.card.CardInfo;
import org.example.card.FollowCard;
import org.example.constant.EffectTiming;
import org.example.game.Effect;
import org.example.game.Play;
import org.example.system.util.Lists;

import java.util.List;

import static org.example.constant.CounterKey.PLAY_NUM;
import org.example.constant.CardRarity;

public class Derivant {

   private CardRarity rarity = CardRarity.BRONZE;
    @Getter
    @Setter
    @CardInfo(
        name = "怨灵",
        job = "死灵术士",
        race = {"灵体"},
        rarity = CardRarity.BRONZE,
        cost = 0,
        atk = 1,
        hp = 1,
        mark = """
        回合结束时：死亡
        """
    )
    public static class Ghost extends FollowCard {

        public void init() {
            setMaxHp(getHp());
            getKeywords().add("疾驰");
            getKeywords().add("游魂");

            addEffects((new Effect(this,this, EffectTiming.EndTurn, obj->
                death()
            )));
        }
    }

    @Getter
    @Setter
    @CardInfo(
        name = "僵尸",
        job = "死灵术士",
        race = {"不死生物"},
        rarity = CardRarity.BRONZE,
        cost = 2,
        atk = 2,
        hp = 2,
        mark = """
        """
    )
    public static class Zombie extends FollowCard {

        public void init() {
            setMaxHp(getHp());
        }
    }

    @Getter
    @Setter
    @CardInfo(
        name = "骷髅",
        job = "死灵术士",
        race = {"不死生物"},
        rarity = CardRarity.BRONZE,
        cost = 1,
        atk = 1,
        hp = 1,
        mark = """
        """
    )
    public static class Skeleton extends FollowCard {

        public void init() {
            setMaxHp(getHp());
        }
    }

    @Getter
    @Setter
    @CardInfo(
        name = "妖精",
        job = "妖精",
        race = {"妖精"},
        rarity = CardRarity.BRONZE,
        cost = 1,
        atk = 1,
        hp = 1,
        mark = """
        瞬念召唤：回合结束时剩余1pp（不多不少）
        """
    )
    public static class Fairy extends FollowCard {

        public void init() {
            setMaxHp(getHp());
            addEffects((new Effect(this,this, EffectTiming.InvocationEnd,
                ()->ownerPlayer().getPpNum() == 1,
                ()->{})));
        }
    }

    @Getter
    @Setter
    @CardInfo(
        name = "妖精萤火",
        job = "妖精",
        race = {"妖精"},
        rarity = CardRarity.BRONZE,
        cost = 0,
        atk = 1,
        hp = 1,
        mark = """
        战吼：如果本回合使用的卡牌数大于2,则本随从消失
        """,
        subMark = "本回合使用的卡牌数等于{}"
    )
    public static class FairyWisp extends FollowCard {

        public String getSubMark() {
            return subMark.replaceAll("\\{}",ownerPlayer().getCount(PLAY_NUM)+"");
        }

        public void init() {
            setMaxHp(getHp());
            setPlay(new Play(()->{
                if(ownerPlayer().getCount(PLAY_NUM)>=2) info.exile(this);
            }));
        }

    }

}
