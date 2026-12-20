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

import java.util.ArrayList;
import java.util.List;
import org.example.constant.CardRarity;

@Getter
@Setter
@CardInfo(
    name = "支配恶魔",
    job = "链锯人",
    race = {"恶魔"},
    rarity = CardRarity.GOLD,
    cost = 5,
    atk = 1,
    hp = 1,
    mark = """
        战吼/回合开始时：找到场上随机一名未装备支配之线的实名随从，装备支配之线
        
        亡语：破坏一个装备支配之线的我方随从，将此卡召还到场上
        """
)
public class Makima extends FollowCard {

    private int slot = 7;
    private int apposition = 1;
    public void init() {
        setMaxHp(getHp());
        getKeywords().add("恶魔转生");
        setPlay(new Play(() -> {
            List<FollowCard> canTarget = new ArrayList<>();
            canTarget.addAll(new ArrayList<>(enemyPlayer().getAreaFollowsAsFollow().stream()
                .filter(followCard ->!(followCard.getName().equals("支配恶魔"))
                    && !(followCard.equipmentNamed("支配之线")))
                .toList()));
            canTarget.addAll(new ArrayList<>(ownerPlayer().getAreaFollowsAsFollow().stream()
                .filter(followCard ->!(followCard.getName().equals("支配恶魔"))
                    && !(followCard.equipmentNamed("支配之线")))
                .toList()));

            if(canTarget.isEmpty())return;

            FollowCard target = Lists.randOf(canTarget);
            if(target.isRealName()){
                equip(createCard(DominatePipe.class));
            }else {
                info.msg(getNameWithOwner()+"发现自己无法支配"+target.getName());
            }

        }));
        addEffects((new Effect(this,this, EffectTiming.BeginTurn, obj->{
            List<FollowCard> canTarget = new ArrayList<>();
            canTarget.addAll(new ArrayList<>(enemyPlayer().getAreaFollowsAsFollow().stream()
                .filter(followCard -> !(followCard.getName().equals("支配恶魔"))
                    && !(followCard.equipmentNamed("支配之线")))
                .toList()));
            canTarget.addAll(new ArrayList<>(ownerPlayer().getAreaFollowsAsFollow().stream()
                .filter(followCard -> !(followCard.getName().equals("支配恶魔"))
                    && !(followCard.equipmentNamed("支配之线")))
                .toList()));
            if(canTarget.isEmpty())return;

            FollowCard target = Lists.randOf(canTarget);
            if(target.isRealName()){
                equip(createCard(DominatePipe.class));
            }else {
                info.msg(getNameWithOwner()+"发现自己无法支配"+target.getName());
            }
        })));

        addEffects((new Effect(this,this, EffectTiming.DeathRattle, obj -> {

            ownerPlayer().getAreaCopy().stream()
                .filter(areaCard -> areaCard instanceof FollowCard follow
                    && follow.equipmentNamed("支配之线"))
                .findAny().ifPresent(areaCard -> {
                    areaCard.destroyedBy(this);
                    ownerPlayer().recall(this);
                });

        })));
    }

    @Getter
    @Setter
    @CardInfo(
        name = "支配之线",
        job = "链锯人",
        rarity = CardRarity.SILVER,
        cost = 2,
        mark = """
        获得随从的控制权
        """
    )
    public static class DominatePipe extends EquipmentCard {

        private int apposition = 0;
        // 数值写进父类字段（原来子类另声明 transient 同名字段，下发给客户端的是父类的 0，手牌里显示 +0）
        { setAddAtk(0); setAddHp(0); }

        public void init() {
            setControl(true);
            setPlay(new Play(()->new ArrayList<>()));

        }
    }

}
