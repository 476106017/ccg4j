package org.example.card.ccg.hunter;

import lombok.Getter;
import lombok.Setter;
import org.example.card.CardInfo;
import org.example.card.AreaCard;
import org.example.card.FollowCard;
import org.example.constant.EffectTiming;
import org.example.game.Effect;
import org.example.game.GameObj;
import org.example.game.Leader;
import org.example.system.util.Lists;

import java.util.List;
import java.util.function.Consumer;
import org.example.constant.CardRarity;

@Getter
@Setter
public class BeaststalkerTavishLeader extends Leader {

   private CardRarity rarity = CardRarity.BRONZE;
    private String name = "野兽追猎者塔维什";
    private String job = "猎人";

    private String skillName = "召唤宠物";
    private String skillMark =  """
        召唤1个动物伙伴
        """;
    private int skillCost = 2;

    private boolean needTarget = false;

    private String mark = "猎人职业的特殊主战者";

    private String overDrawMark =  """
        对自己造成疲劳伤害
        """;

    private Consumer<Integer> overDraw = integer -> {
        for (int i = 0; i < integer; i++) {
            ownerPlayer().wearyDamaged();
        }
    };

    @Override
    public void skill(GameObj target) {
        super.skill(target);

        switch ((int)(Math.random()*3)){
            case 0 -> ownerPlayer().summon(createCard(Misha.class));
            case 1 -> ownerPlayer().summon(createCard(Huffer.class));
            case 2 -> ownerPlayer().summon(createCard(Leokk.class));
        }
    }

    @Getter
    @Setter
    @CardInfo(name = "米莎", job = "猎人", race = {"野兽"}, rarity = CardRarity.BRONZE, cost = 3, atk = 4, hp = 4)
    public static class Misha extends FollowCard {

        public void init() {
            setMaxHp(getHp());
            getKeywords().add("守护");
        }
    }
    @Getter
    @Setter
    @CardInfo(name = "霍弗", job = "猎人", race = {"野兽"}, rarity = CardRarity.BRONZE, cost = 3, atk = 4, hp = 2)
    public static class Huffer extends FollowCard {

        public void init() {
            setMaxHp(getHp());
            getKeywords().add("疾驰");
        }
    }
    @Getter
    @Setter
    @CardInfo(
        name = "雷欧克",
        job = "猎人",
        race = {"野兽"},
        rarity = CardRarity.BRONZE,
        cost = 3,
        atk = 2,
        hp = 4,
        mark = """
            入场时：我方全体随从+1/+0
            我方召唤时：使其+1/+0
            """
    )
    public static class Leokk extends FollowCard {

        public void init() {
            setMaxHp(getHp());
            addEffects((new Effect(this,this, EffectTiming.Entering, obj->{
                ownerPlayer().getAreaFollowsAsFollow().forEach(p->p.addStatus(1,0));
            })));
            addEffects((new Effect(this,this, EffectTiming.WhenSummon, obj->{
                List<AreaCard> summonedCards = (List<AreaCard>) obj;
                summonedCards.forEach(p->{
                    if(p instanceof FollowCard followCard)
                        followCard.addStatus(1,0);
                });
            })));
        }
    }
}
