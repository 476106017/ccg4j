package org.example.card.anime.chainsawman.follow;

import lombok.Getter;
import lombok.Setter;
import org.example.card.CardInfo;
import org.example.card.EquipmentCard;
import org.example.card.FollowCard;
import org.example.constant.EffectTiming;
import org.example.game.Effect;
import org.example.game.Play;
import org.example.system.util.Lists;

import java.util.List;
import org.example.constant.CardRarity;

@Getter
@Setter
@CardInfo(
    name = "链锯恶魔",
    job = "链锯人",
    race = {"恶魔"},
    rarity = CardRarity.SILVER,
    cost = 1,
    atk = 1,
    hp = 3,
    mark = """
        战吼：增加1张链锯形态到手牌
        击杀时：如果对象是恶魔，则将其沉默并除外；
        超杀:当前装备中的链锯形态可使用次数+1
        """
)
public class ChainsawMan extends FollowCard {

    private int slot = 7;
    private int apposition = 1;

    public void init() {
        setMaxHp(getHp());
        getKeywords().add("恶魔转生");

        setPlay(new Play(() ->
            ownerPlayer().addHand(createCard(ChainsawMode.class))
        ));

        addEffects((new Effect(this,this, EffectTiming.WhenKill,
            obj -> {
                FollowCard followCard = (FollowCard) obj;
                if(followCard.getHp() < 0){
                    if (equipped() && "链锯模式".equals(getEquipment().getName())) {
                        getEquipment().addCountdown(1);
                    }
                }
                if(followCard.getRace().contains("恶魔")){
                    followCard.purify();
                    getInfo().exile(followCard);
                }
            })));
    }

    @Getter
    @Setter
    @CardInfo(name = "链锯模式", job = "链锯人", race = {"装备", "灵魂绑定"}, rarity = CardRarity.SILVER, cost = 3)
    public static class ChainsawMode extends EquipmentCard {

        private int apposition = 0;
        // 数值写进父类字段（原来子类另声明 transient 同名字段，下发给客户端的是父类的 0，手牌里显示 +0）
        { setAddAtk(2); setAddHp(2); }

        public void init() {
            setCountdown(1);
            getKeywords().add("突进");
            getKeywords().add("自愈");
            getKeywords().add("重伤");

            setPlay(new Play(
                // 灵魂绑定：只能装备给创造它的那只链锯恶魔
                ()->ownerPlayer().getAreaFollowsAsGameObj().stream()
                    .filter(gameObj -> gameObj == getParent()).toList(),true,
                gameObjs -> {}));

        }

    }

}
