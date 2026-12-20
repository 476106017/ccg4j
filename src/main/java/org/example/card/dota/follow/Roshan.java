package org.example.card.dota.follow;

import lombok.Getter;
import lombok.Setter;
import org.example.card.CardInfo;
import org.example.card.Card;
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
    name = "Roshan",
    job = "dota",
    race = {"野怪"},
    rarity = CardRarity.RAINBOW,
    cost = 6,
    atk = 3,
    hp = 9,
    mark = """
        入场时：装备不朽盾
        """
)
public class Roshan extends FollowCard {

    public void init() {
        setMaxHp(getHp());
        getKeywords().add("魔法护盾");
        addEffects(new Effect(this,this,EffectTiming.Entering,()->
            this.equip(createCard(ImmortalGuard.class))
        ));
    }

    @Getter
    @Setter
    @CardInfo(
        name = "不朽之守护",
        job = "dota",
        rarity = CardRarity.GOLD,
        cost = 2,
        mark = """
        战吼:使装备者获得【复生】
        """,
        subMark = "信春哥，得永生"
    )
    public static class ImmortalGuard extends EquipmentCard {

        // 数值写进父类字段（原来子类另声明 transient 同名字段，下发给客户端的是父类的 0，手牌里显示 +0）
        { setAddAtk(0); setAddHp(0); }

        public void init() {
            setRace(Lists.ofStr("圣遗物"));
            getKeywords().add("死亡掉落");
            setPlay(new Play(
                ()->ownerPlayer().getAreaFollowsAsGameObj(),true,
                gameObj -> ((Card)gameObj).addKeyword("复生")));
        }
    }
}
