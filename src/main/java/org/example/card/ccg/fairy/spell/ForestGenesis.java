package org.example.card.ccg.fairy.spell;

import lombok.Getter;
import lombok.Setter;
import org.example.card.CardInfo;
import org.example.card.*;
import org.example.constant.EffectTiming;
import org.example.game.Effect;
import org.example.game.Play;
import org.example.system.util.Lists;

import java.util.ArrayList;
import java.util.List;

import static org.example.constant.CounterKey.PLAY_NUM;
import static org.example.constant.CounterKey.TRANSMIGRATION_NUM;
import org.example.constant.CardRarity;

@Getter
@Setter
@CardInfo(
    name = "森林模式",
    job = "妖精",
    race = {"灾厄"},
    rarity = CardRarity.GOLD,
    cost = 1,
    mark = """
        将1张永恒树苗洗入牌堆。
        """
)
public class ForestGenesis extends SpellCard {

    public void init() {
        setPlay(new Play(() -> {
                List<Card> addCards = new ArrayList<>();
                addCards.add(createCard(EternalSeedling.class));
                ownerPlayer().addDeck(addCards);
            }));
    }

    @Getter
    @Setter
    @CardInfo(
        name = "永恒树苗",
        job = "妖精",
        race = {"植物"},
        rarity = CardRarity.SILVER,
        cost = 0,
        atk = 0,
        hp = 1,
        mark = """
        瞬念召唤：回合开始时
        离场时：将1张永恒树苗洗入牌堆；如果墓地中的永恒树苗数量大于3，且场上没有永恒庭园，则召唤1个永恒庭园到场上
        轮回时：将1张永恒之花洗入牌堆
        """,
        subMark = "墓地中的永恒树苗数量:{count}"
    )
    public static class EternalSeedling extends FollowCard {

        public String getSubMark() {
            long count = ownerPlayer().getGraveyard().stream()
                .filter(card -> card instanceof EternalSeedling)
                .count();

            return subMark.replaceAll("\\{count}", count+"");
        }

        public void init() {
            setMaxHp(getHp());
            addEffects((new Effect(this,this, EffectTiming.InvocationBegin,
                ()->true,
                ()->{}
            )));

            addEffects((new Effect(this,this, EffectTiming.Leaving,
                ()->{
                    List<Card> addCards = new ArrayList<>();
                    addCards.add(createCard(EternalSeedling.class));
                    ownerPlayer().addDeck(addCards);

                    // 墓地中的永恒树苗数量大于3，且场上没有永恒庭园
                    long count = ownerPlayer().getGraveyard().stream()
                        .filter(card -> card instanceof EternalSeedling)
                        .count();
                    if(count >= 3 && ownerPlayer().getArea().stream()
                        .filter(areaCard->areaCard instanceof EternalGarden).findAny().isEmpty()){
                        ownerPlayer().summon(createCard(EternalGarden.class));
                    }
                }
            )));

            addEffects((new Effect(this,this, EffectTiming.Transmigration,
                ()->{
                    List<Card> addCards = new ArrayList<>();
                    addCards.add(createCard(EternalBloom.class));
                    ownerPlayer().addDeck(addCards);
                }
            )));
        }

    }

    @Getter
    @Setter
    @CardInfo(
        name = "永恒之花",
        job = "妖精",
        race = {"植物"},
        rarity = CardRarity.GOLD,
        cost = 0,
        atk = 0,
        hp = 1,
        mark = """
        瞬念召唤：回合开始时
        离场时：摧毁我方场上所有植物，每摧毁1张，便随机破坏1张对手随从卡，并且抽1张牌
        轮回时：将1张永恒森林洗入牌堆
        突进
        """
    )
    public static class EternalBloom extends FollowCard {

        public void init() {
            setMaxHp(getHp());
            getKeywords().add("突进");

            addEffects((new Effect(this,this, EffectTiming.InvocationBegin,
                ()->true,
                ()->{}
            )));

            addEffects((new Effect(this,this, EffectTiming.Leaving,
                ()->{
                    List<AreaCard> plants = new ArrayList<>();
                    ownerPlayer().getArea().stream()
                        .filter(areaCard -> areaCard.getRace().contains("植物"))
                        .forEach(plants::add);
                    plants.forEach(plantCard->{
                        if(plantCard.atArea()){
                            plantCard.death();
                            // 随机破坏1张对手随从卡（对手场上没有随从时落空，原来这里会数组越界中断整个效果）
                            List<AreaCard> enemyFollows = enemyPlayer().getArea().stream()
                                .filter(areaCard -> areaCard instanceof FollowCard).toList();
                            if(!enemyFollows.isEmpty())
                                enemyFollows.get((int) (enemyFollows.size() * Math.random())).death();
                            ownerPlayer().draw(1);
                        }
                    });
                }
            )));

            addEffects((new Effect(this,this, EffectTiming.Transmigration,
                ()->{
                    List<Card> addCards = new ArrayList<>();
                    addCards.add(createCard(EternalForest.class));
                    ownerPlayer().addDeck(addCards);
                }
            )));

        }

    }
    @Getter
    @Setter
    @CardInfo(
        name = "永恒庭园",
        job = "妖精",
        race = {"庭园"},
        rarity = CardRarity.GOLD,
        cost = 5,
        mark = """
        回合结束时：回复主战者X点生命，并且轮回X：妖精随从卡（X是本回合使用的卡牌数）
        """,
        subMark = "X等于{}"
    )
    public static class EternalGarden extends AmuletCard {

        public String getSubMark() {
            return subMark.replaceAll("\\{}", ownerPlayer().getCount(PLAY_NUM)+"");
        }

        public void init() {
            addEffects((new Effect(this,this, EffectTiming.EndTurn, obj->{
                Integer x = ownerPlayer().getCount(PLAY_NUM);
                ownerPlayer().heal(x);

                ownerPlayer().transmigration(card ->
                    card instanceof FollowCard followCard && "妖精".equals(followCard.getJob()),x);
            })));
        }

    }

    @Getter
    @Setter
    @CardInfo(
        name = "永恒森林",
        job = "妖精",
        race = {"终极灾厄"},
        rarity = CardRarity.LEGENDARY,
        cost = 0,
        mark = """
        揭示:回合开始时
        主战者增加10点血上限。
        如果轮回数小于30个，则将1张永恒森林洗入牌堆；
        如果轮回数大于30个，则赢得胜利；
        """,
        subMark = "轮回数：{count}个"
    )
    public static class EternalForest extends SpellCard {

        public String getSubMark() {
            return subMark.replaceAll("\\{count}",ownerPlayer().getCount(TRANSMIGRATION_NUM)+"");
        }

        public void init() {

            setPlay(new Play(() -> {
                ownerPlayer().addHpMax(10);

                long count = ownerPlayer().getCount(TRANSMIGRATION_NUM);
                if(count < 30){
                    List<Card> addCards = new ArrayList<>();
                    addCards.add(createCard(EternalForest.class));
                    ownerPlayer().addDeck(addCards);
                }else {
                    info.gameset(ownerPlayer());
                }
            }));

            addEffects((new Effect(this,this, EffectTiming.InvocationBegin,
                ()->true,
                ()->{})));
        }
    }
}
