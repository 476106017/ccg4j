package org.example.card.ccg.nemesis;

import lombok.Getter;
import lombok.Setter;
import org.example.card.CardInfo;
import org.example.card.*;
import org.example.card._derivant.Derivant;
import org.example.card.ccg.hunter.Rexxar;
import org.example.constant.EffectTiming;
import org.example.game.*;
import org.example.system.Database;
import org.example.system.util.Lists;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import org.example.constant.CardRarity;

@Getter
@Setter
public class Yuwan extends Leader {

   private CardRarity rarity = CardRarity.BRONZE;
    private String name = "伊昂";
    private String job = "复仇者";

    private String skillName = "虚空解析";
    private String skillMark = """
        将1张手牌加入牌堆，召唤1个解析的造物
        """;
    private int skillCost = 2;

    private String mark = "鱼丸";
    // 超抽效果
    private String overDrawMark = """
        输掉游戏。
        """;

    @Override
    public List<GameObj> targetable() {
        List<GameObj> targetable = super.targetable();
        targetable.addAll(ownerPlayer().getHand());
        return targetable;
    }

    @Override
    public void skill(GameObj target) {
        super.skill(target);
        PlayerInfo playerInfo = ownerPlayer();

        // 将1张手牌加入牌堆
        playerInfo.backToDeck((Card) target);

        // 召唤1个解析的造物
        playerInfo.summon(createCard(AnalyzingArtifact.class));

    }

    @Getter
    @Setter
    @CardInfo(
        name = "解析的造物",
        job = "复仇者",
        race = {"创造物"},
        rarity = CardRarity.BRONZE,
        cost = 1,
        atk = 2,
        hp = 1,
        mark = """
            亡语：抽1张牌
            """
    )
    public static class AnalyzingArtifact extends FollowCard {

        public void init() {
            setMaxHp(getHp());
            addEffects((new Effect(this, this, EffectTiming.DeathRattle, obj -> {
                ownerPlayer().draw(1);
            })));
        }
    }
    @Getter
    @Setter
    @CardInfo(
        name = "古老的创造物",
        job = "复仇者",
        race = {"创造物"},
        rarity = CardRarity.BRONZE,
        cost = 1,
        atk = 3,
        hp = 1,
        mark = """
            """
    )
    public static class AncientArtifact extends FollowCard {

        public void init() {
            setMaxHp(getHp());
            getKeywords().add("突进");
        }
    }

    @Getter
    @Setter
    @CardInfo(
        name = "神秘的创造物",
        job = "复仇者",
        race = {"创造物"},
        rarity = CardRarity.BRONZE,
        cost = 3,
        atk = 2,
        hp = 3,
        mark = """
            战吼：抽取1张卡片。
            """
    )
    public static class MysticArtifact extends FollowCard {

        public void init() {
            setMaxHp(getHp());
            getKeywords().add("守护");
            setPlay(new Play(()->{
                ownerPlayer().draw(1);
            }));
        }
    }
    @Getter
    @Setter
    @CardInfo(
        name = "增殖的创造物",
        job = "复仇者",
        race = {"创造物"},
        rarity = CardRarity.BRONZE,
        cost = 3,
        atk = 2,
        hp = 2,
        mark = """
            战吼：召唤1个增殖的创造物到战场上。
            """
    )
    public static class BifurcatingArtifact extends FollowCard {

        public void init() {
            setMaxHp(getHp());
//            getKeywords().add("突进"); // TODO 加强
            setPlay(new Play(()->{
                ownerPlayer().summon(createCard(BifurcatingArtifact.class));
            }));
        }
    }

    @Getter
    @Setter
    @CardInfo(
        name = "绚烂的创造物",
        job = "复仇者",
        race = {"创造物"},
        rarity = CardRarity.BRONZE,
        cost = 5,
        atk = 4,
        hp = 3,
        mark = """
            亡语：搜索1张创造物卡
            """
    )
    public static class RadiantArtifact extends FollowCard {

        public void init() {
            setMaxHp(getHp());
            getKeywords().add("疾驰");
            addEffects((new Effect(this,this, EffectTiming.DeathRattle, obj->
                ownerPlayer().draw(card -> card.hasRace("创造物")))));
        }
    }
    @Getter
    @Setter
    @CardInfo(
        name = "守御的创造物",
        job = "复仇者",
        race = {"创造物"},
        rarity = CardRarity.BRONZE,
        cost = 5,
        atk = 4,
        hp = 6,
        mark = """
            """
    )
    public static class BarrierArtifact extends FollowCard {

        public void init() {
            setMaxHp(getHp());
            getKeywords().add("剧毒");
            getKeywords().add("守护");
        }
    }
    @Getter
    @Setter
    @CardInfo(
        name = "锋锐的创造物",
        job = "复仇者",
        race = {"创造物"},
        rarity = CardRarity.BRONZE,
        cost = 5,
        atk = 3,
        hp = 4,
        mark = """
            """
    )
    public static class KeenedgeArtifact extends FollowCard {

        public void init() {
            setMaxHp(getHp());
            getKeywords().add("突进");
            getKeywords().add("吸血");
        }
    }
    @Getter
    @Setter
    @CardInfo(
        name = "迅袭的创造物\n",
        job = "复仇者",
        race = {"创造物"},
        rarity = CardRarity.BRONZE,
        cost = 5,
        atk = 2,
        hp = 2,
        mark = """
            亡语：给予敌方的主战者2点伤害。
            """
    )
    public static class AirstrikeArtifact extends FollowCard {

        public void init() {
            setMaxHp(getHp());
            getKeywords().add("疾驰");
            addEffects((new Effect(this,this, EffectTiming.DeathRattle, obj->
                info.damageEffect(this,enemyLeader(),2))));
        }
    }
    @Getter
    @Setter
    @CardInfo(
        name = "典范转移",
        job = "复仇者",
        race = {""},
        rarity = CardRarity.BRONZE,
        cost = 7,
        mark = """
            无限注能（1），创造物卡：本卡费用-1
            发现其中1张并召唤：
            ‧守御的创造物
            ‧锋锐的创造物
            ‧迅袭的创造物
            """
    )
    public static class ParadigmShift extends SpellCard {

        public void init() {

            addEffects((new Effect(this,this,
                EffectTiming.Charge,obj->{
                final AreaCard areaCard = (AreaCard) obj;
                return areaCard.hasRace("创造物");
            }, obj -> addCost(-1))));

            setPlay(new Play(
                ()-> ownerPlayer().discoverCard(
                    List.of(Database.getPrototype(Yuwan.BarrierArtifact.class),
                        Database.getPrototype(Yuwan.KeenedgeArtifact.class),
                        Database.getPrototype(Yuwan.AirstrikeArtifact.class)),
                prototype -> ownerPlayer().summon((AreaCard) prototype.copyBy(ownerPlayer())))));
        }
    }
}
