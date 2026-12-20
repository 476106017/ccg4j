package org.example.card;

import lombok.Getter;
import lombok.Setter;
import org.example.constant.EffectTiming;
import org.example.game.Aura;
import org.example.game.LeaderAura;
import org.example.game.EventType;
import org.example.game.GameObj;
import org.example.system.util.Lists;
import org.springframework.util.CollectionUtils;

import java.util.ArrayList;
import java.util.List;
import java.util.function.BiConsumer;
import java.util.function.Predicate;

import static org.example.constant.CounterKey.DEATH_PREFIX;


@Getter
@Setter
public abstract class AreaCard extends Card{
    private transient int leaveIndex = -1;// 离场时所在的下标
    /** 此卡在场时提供给己方随从的光环，见 {@link Aura} */
    private transient List<Aura> auras = new ArrayList<>();
    /** 此卡在场时提供给主战者的光环，见 {@link LeaderAura} */
    private transient List<LeaderAura> leaderAuras = new ArrayList<>();
    /** 是否提供光环（下发给客户端显示闪电标志；光环列表本身是 transient 不下发） */
    private boolean hasAura = false;

    /** 光环列表变化后调用，同步 hasAura */
    public void refreshHasAura() {
        hasAura = !auras.isEmpty() || !leaderAuras.isEmpty();
    }

    /** 只要此卡在场上，side 一方的主战者拥有【timing：action】（canEffect 为生效条件） */
    public void addLeaderAura(Aura.Side side, EffectTiming timing,
                              java.util.function.Predicate<Object> canEffect, java.util.function.Consumer<Object> action) {
        leaderAuras.add(new LeaderAura(this, side, timing, canEffect, action));
        hasAura = true;
    }

    /** 若此卡在场上，符合条件的我方随从拥有【timing：action】 */
    public void addAura(Predicate<FollowCard> target, EffectTiming timing, String mark,
                        BiConsumer<FollowCard, Object> action) {
        addAura(Aura.Side.OWN, target, timing, mark, action);
    }

    /** 若此卡在场上，side 一方符合条件的随从拥有【timing：action】 */
    public void addAura(Aura.Side side, Predicate<FollowCard> target, EffectTiming timing, String mark,
                        BiConsumer<FollowCard, Object> action) {
        auras.add(Aura.effect(this, side, target, timing, mark, action));
        hasAura = true;
    }

    /** 若此卡在场上，side 一方符合条件的随从拥有【keyword】 */
    public void addKeywordAura(Aura.Side side, Predicate<FollowCard> target, String keyword) {
        auras.add(Aura.keyword(this, side, target, keyword));
        hasAura = true;
    }
    public abstract String getType();
    public void fanfare(){
        Integer randChoice = (int) (getPlay().choiceNum()* Math.random()+1);

        List<GameObj> randTarget = getPlay().canTargets().get().stream().map(list -> {
            if (CollectionUtils.isEmpty(list)) return null;
            return Lists.randOf(list);
        }).toList();
        if(getPlay().mustTarget() && randTarget.contains(null))return;

        getPlay().effect().accept(randChoice,randTarget);
    }

    // 准备破坏
    public transient GameObj destroyedBy = null;

    public void setDestroyedBy(GameObj destroyedBy) {
        if(info.addEvent(this,EventType.Destroy))
            this.destroyedBy = destroyedBy;
    }

    public void backToHand(){
        if(!atArea())return;

        info.msg(getNameWithOwner() + "返回手牌！");
        if(hasKeyword("魔法免疫")){
            getInfo().msg(getNameWithOwner() + "免疫了本次返回手牌！");
            return;
        }
        if(hasKeyword("魔法护盾")){
            getInfo().msg(getNameWithOwner() + "的魔法护盾抵消了本次返回手牌！");
            removeKeyword("魔法护盾");
            return;
        }


        removeWhenAtArea();
        tempEffects(EffectTiming.Leaving);


        if (this instanceof FollowCard followCard){
            // 随从回去，装备破坏
            if (followCard.equipped()) {
                info.msg(getNameWithOwner() + "的装备被留在了战场！");
                followCard.getEquipment().death();
            }
            // 重置随从到初始状态
            FollowCard prototypeFollow = (FollowCard) followCard.prototype();
            followCard.setAtk(prototypeFollow.getAtk());
            followCard.setHp(prototypeFollow.getHp());
            followCard.setMaxHp(prototypeFollow.getMaxHp());
            followCard.setTurnAttack(0);
            followCard.setTurnAttackMax(1);
            followCard.setTurnAge(0);
            followCard.setCanAttack(false);
            followCard.setCanDash(false);
            // 清除所有临时关键字和效果（保留离场时效果已经在removeWhenAtArea中处理）
            followCard.getKeywords().clear();
            followCard.getKeywords().addAll(prototypeFollow.getKeywords());
        }else if (this instanceof AmuletCard amuletCard){
            amuletCard.setCountDown(((AmuletCard)(amuletCard.prototype())).getCountDown());
        }

        ownerPlayer().addHand(this);

        tempEffects(EffectTiming.WhenBackToHand);
    }
    public boolean destroyed(){
        // 受伤后生命归零是结算死亡，不是效果破坏：【无法破坏】挡不住
        boolean zeroHp = this instanceof FollowCard f && f.getHp() <= 0;
        return destroyedBy!=null && destroyedBy(destroyedBy, zeroHp);
    }

    public boolean destroyedBy(GameObj from){
        return destroyedBy(from, false);
    }

    /** @param zeroHp 生命归零的结算死亡（不是效果直接破坏），【无法破坏】不生效 */
    public boolean destroyedBy(GameObj from, boolean zeroHp){
        if(!atArea())return false;

        if(!zeroHp && hasKeyword("无法破坏")) {
            info.msg(getNameWithOwner() + "无法破坏！");
            return false;
        }
        if(!zeroHp && hasKeyword("魔法免疫")){
            getInfo().msg(getNameWithOwner() + "免疫了本次破坏！");
            return true;
        }
        if(!zeroHp && hasKeyword("魔法护盾")){
            getInfo().msg(getNameWithOwner() + "的魔法护盾抵消了本次破坏！");
            removeKeyword("魔法护盾");
            return true;
        }
        info.msg(getNameWithOwner() + "被"+from.getNameWithOwner()+"破坏！");
        death();
        if(this instanceof FollowCard thisFollow && from instanceof Card card){
            card.tempEffects(EffectTiming.WhenKill,thisFollow);
        }
        return true;
    }

    public void death(){
        if(!atArea())return;
        info.msg(getNameWithOwner()+"正在送入墓地");

        if(hasKeyword("游魂")){
            info.msg("墓地拒绝了【游魂】！");
            info.exile(this);
            return;
        }

        // 注能
        ownerPlayer().getHand().forEach(card ->card.tempEffects(EffectTiming.Charge,this));

        removeWhenAtArea();
        ownerPlayer().count(DEATH_PREFIX+getName());
        tempEffects(EffectTiming.Leaving);
        tempEffects(EffectTiming.DeathRattle);
        ownerLeader().tempEffects(EffectTiming.Charge,this);

        // 复生时，保留装备，不进墓地，原地重新召唤
        if(hasKeyword("复生")){
            removeKeyword("复生");
            if(this instanceof FollowCard followCard)followCard.setHp(1);
            ownerPlayer().summon(this);
            return;
        }

        if (this instanceof FollowCard followCard){

            if (followCard.equipped()) {
                followCard.getEquipment().death();
            }
        }

        ownerPlayer().addGraveyard(this);
    }
}
