package org.example.card.other.rule.spell;

import lombok.Getter;
import lombok.Setter;
import org.example.card.CardInfo;
import org.example.card.FollowCard;
import org.example.card.SpellCard;
import org.example.game.Play;
import org.example.system.util.Lists;

import java.util.List;
import org.example.constant.CardRarity;

@Getter
@Setter
@CardInfo(
    name = "鸡与蛋的悖论",
    job = "游戏规则",
    rarity = CardRarity.BRONZE,
    cost = 2,
    mark = """
        召唤1只2/2的孵蛋机366型、和1只0/1的鸡蛋
        他们是由互相创造的
        """
)
public class HenAndEgg extends SpellCard {

    public void init() {
        setPlay(new Play(()->{
            HatchBot366 angryHen = createCard(HatchBot366.class);
            Egg egg = createCard(Egg.class);
            angryHen.changeParent(egg);
            egg.changeParent(angryHen);
            ownerPlayer().summon(angryHen);
            ownerPlayer().summon(egg);
        }));
    }

    @Getter
    @Setter
    @CardInfo(
        name = "孵蛋机366型",
        job = "游戏规则",
        race = {"机械"},
        rarity = CardRarity.BRONZE,
        cost = 2,
        atk = 2,
        hp = 2,
        mark = """
            战吼：使战场的全部鸡蛋变成孵蛋机366型
            """
    )
    public static class HatchBot366 extends FollowCard {

        public void init() {
            setMaxHp(getHp());
            setPlay(new Play(() -> {
                ownerPlayer().getAreaFollowsBy(followCard -> followCard instanceof Egg)
                    .forEach(areaCard -> info.transform(areaCard,createCard(HatchBot366.class)));
            }));
        }
    }
    @Getter
    @Setter
    @CardInfo(name = "鸡蛋", job = "游戏规则", race = {"机械"}, rarity = CardRarity.BRONZE, cost = 0, atk = 0, hp = 1)
    public static class Egg extends FollowCard {

        public void init() {
            setMaxHp(getHp());
        }
    }
}
