package org.example.card;

import lombok.Getter;
import lombok.Setter;
import org.example.constant.CardType;
import org.example.constant.EffectTiming;
import org.example.game.Damage;
import org.example.game.Effect;
import org.example.game.GameObj;

import java.util.ArrayList;
import java.util.List;

@Getter
@Setter
public abstract class FollowCard extends AreaCard {
    public final CardType TYPE = CardType.FOLLOW;
    protected int atk = 0;
    protected int hp = 0;

    /** 光环赋予的效果说明（每次推送棋盘时刷新），前端追加在描述后面 */
    private String auraMark = "";
    /** 光环赋予的关键词（每次推送棋盘时刷新），前端并入关键词显示 */
    private List<String> auraKeywords = new ArrayList<>();
    /** 原始攻击力/生命上限（卡面印的数字），前端据此把被增益的数字显示成绿色、被削弱的显示成暗黄色。
     *  有 @CardInfo 时构造即确定；数据驱动卡等没有注解的，第一次改攻防时由 captureBaseStats 记录 */
    private Integer baseAtk = null;
    private Integer baseMaxHp = null;

    {
        CardInfo ci = getClass().getAnnotation(CardInfo.class);
        if (ci != null) {
            atk = ci.atk();
            hp = ci.hp();
            baseAtk = ci.atk();
            baseMaxHp = ci.hp();
        }
    }
    private int maxHp = hp;
    private boolean silenced = false;// 被沉默过：前端把描述划掉、隐藏亡语/触发图标
    private boolean canAttack = false;// 前端展示绿色边缘
    private boolean canDash = false;// 前端展示橙色边缘
    private transient boolean needSettle = false; // 是否需要结算
    private transient int turnAge = 0;
    private transient int turnAttackMax = 1;
    private transient int turnAttack = 0;
    private transient EquipmentCard equipment;
    // equipment 是 transient（避免循环引用），Gson 不会下发；推送棋盘前在 GameInfo.pushInfo 里填这份摘要给前端显示
    private java.util.Map<String, Object> equipmentInfo = null;

    public void refreshEquipmentInfo(){
        EquipmentCard e = getEquipment();
        if(e == null){
            equipmentInfo = null;
            return;
        }
        java.util.Map<String, Object> m = new java.util.LinkedHashMap<>();
        m.put("name", e.getName());
        m.put("TYPE", e.TYPE.name());// 和卡牌对象下发的 TYPE 一致（EQUIP）
        m.put("cost", e.getCost());
        m.put("mark", e.getMark());
        m.put("job", e.getJob());
        m.put("rarity", e.getRarity());
        m.put("race", e.getRace());
        m.put("keywords", e.getKeywords());
        m.put("addAtk", e.getAddAtk());
        m.put("addHp", e.getAddHp());
        m.put("countdown", e.getCountdown());
        equipmentInfo = m;
    }
    private transient Damage incommingDamage = null;

    public void setIncommingDamage(Damage incommingDamage) {
        // info.msg(incommingDamage.getFrom().getId()+"对"+incommingDamage.getTo().getId()+"造成的伤害效果已被记录");
        info.getIncommingDamages().add(incommingDamage);
    }

    @Override
    public String getType() {
        return TYPE.getName();
    }

    public void equip(EquipmentCard equipmentCard) {
        // 解除之前的装备
        if (equipped()) {
            getEquipment().death();
            if (!atArea()) {
                info.msg(getNameWithOwner() + "没来得及装备" + equipmentCard.getId());
                equipmentCard.death();
                return;
            }
        }
        info.msg(getNameWithOwner() + "成功装备了" + equipmentCard.getId());
        setEquipment(equipmentCard);
        if (equipmentCard.isControl() && getOwner() != equipmentCard.getOwner()) {
            info.msg(getNameWithOwner() + "被" + enemyPlayer().getName() + "控制！");
            removeWhenAtArea();
            setOwner(equipmentCard.getOwner());
            addKeyword("被控制");
            ownerPlayer().addArea(this);

        }
        addKeywords(equipmentCard.getKeywords());
        addStatus(equipmentCard.getAddAtk(), equipmentCard.getAddHp());
        equipmentCard.setTarget(this);
        equipmentCard.tempEffects(EffectTiming.Entering);
    }

    public boolean equipped() {
        return getEquipment() != null;
    }

    public boolean equipmentNamed(String s) {
        return equipped() && getEquipment().getName().equals(s);
    }

    public void expireEquip() {
        int canUse = getEquipment().getCountdown();
        if (canUse > 0) {
            getEquipment().setCountdown(canUse - 1);
        }
    }

    public void expireEquipSettlement() {
        if (atArea()) {
            int canUse = getEquipment().getCountdown();
            if (canUse == 0) {
                // 用完了销毁
                getEquipment().death();
            }
        }
    }

    /**
     * 回复生命值
     * @return 过量治疗量：回复量超出已损失生命的部分（没有回复或无法回复时为 0），供【过量治疗】效果判断
     */
    public int heal(int hp) {
        if (!atArea())
            return 0;
        if (hasKeyword("无法回复")) {
            info.msg(this.getNameWithOwner() + "无法回复生命值！（剩余" + this.getHp() + "点生命值）");
            return 0;
        }
        if (hp > 0) {
            int oldHp = getHp();
            setHp(Math.min(getMaxHp(), getHp() + hp));
            info.msg(this.getNameWithOwner() + "回复" + (getHp() - oldHp) + "点（剩余" + this.getHp() + "点生命值）");
            if (getHp() > oldHp) addHistory("为其回复" + (getHp() - oldHp) + "点生命", "回复" + (getHp() - oldHp) + "点生命");
            return Math.max(0, hp - (getHp() - oldHp));
        } else {
            info.msg(this.getNameWithOwner() + "没有回复生命值（剩余" + this.getHp() + "点生命值）");
            return 0;
        }
    }

    public void purify() {
        if (!atArea())
            return;
        info.msg(this.getNameWithOwner() + "被沉默！");
        addHistory("使其被沉默", "被沉默");
        silenced = true;
        getKeywords().clear();
        // 沉默也会让它提供的光环失效（原来只清了效果，像阿秋霸这种全场守护在沉默后依然生效）
        getAuras().clear();
        getLeaderAuras().clear();
        refreshHasAura();
        List<Effect> noLongerAtArea = new ArrayList<>(getEffects(EffectTiming.WhenNoLongerAtArea));
        getEffects().clear();
        noLongerAtArea.forEach(effect -> effect.getEffect().accept(null));
    }

    public void captureBaseStats() {
        if (this.baseAtk == null) {
            this.baseAtk = this.getAtk();
        }
        if (this.baseMaxHp == null) {
            this.baseMaxHp = this.getMaxHp();
        }
    }

    public void setAtk(int atk) {
        if (this.atk != atk) noteInfluence();
        this.atk = atk;
    }

    public void setMaxHp(int maxHp) {
        if (this.maxHp != maxHp) noteInfluence();
        this.maxHp = maxHp;
    }

    public void addStatus(int atk, int hp) {
        if (atk == 0 && hp == 0)
            return;

        // 捕获基础数值（如果还没捕获过）
        if (this.baseAtk == null)
            this.baseAtk = this.getAtk();
        if (this.baseMaxHp == null)
            this.baseMaxHp = this.getMaxHp();

        // region 构造消息
        StringBuilder sb = new StringBuilder();
        sb.append(this.getNameWithOwner()).append("获得了");
        if (atk > 0)
            sb.append("+");
        sb.append(atk).append("/");
        if (hp > 0)
            sb.append("+");
        sb.append(hp);
        info.msg(sb.toString());
        String delta = (atk >= 0 ? "+" : "") + atk + "/" + (hp >= 0 ? "+" : "") + hp;
        addHistory("使其" + delta, delta);
        // endregion 构造消息

        int finalAtk = this.getAtk() + atk;
        int finalHp = this.getHp() + hp;
        int finalMaxHp = this.getMaxHp() + hp;
        setAtk(Math.max(0, finalAtk));
        setHp(finalHp);
        setMaxHp(finalMaxHp);
        if (getHp() <= 0) {
            death();
        }
    }

    public void turnAttackOnce() {
        setTurnAttack(getTurnAttack() + 1);
    }

    /** 被 from 指定为目标：敌方发起时触发“被指定时”（在效果结算之前） */
    public void targetedBy(GameObj from) {
        if (from == null || from.getOwner() == getOwner() || !atArea()) return;
        useEffectsAndSettle(EffectTiming.WhenTargeted, from);
    }

    public void attack(GameObj target) {
        // 已离场、或生命值已归零只是还没结算死亡的随从不能再攻击（原来受伤时效果会让 -4 血的随从继续攻击）；
        // 目标随从已经不在场也不攻击
        if (!atArea() || getHp() <= 0) return;
        if (target instanceof FollowCard tf && (!tf.atArea() || tf.getHp() <= 0)) return;
        info.msg(getNameWithOwner() + "攻击了对手的" + target.getId() + "！");

        turnAttackOnce();// 总之攻击过一次
        // 攻击主战者只写“敌方/我方主战者”（站在这张卡的立场），攻击随从写随从名
        addHistory(null, "", target instanceof org.example.game.Leader
                ? (target.getOwner() == getOwner() ? "攻击了我方主战者" : "攻击了敌方主战者")
                : "攻击了" + target.getName());
        if (target instanceof FollowCard defender) defender.targetedBy(this);

        Damage damage = new Damage(this, target);

        ownerLeader().useEffectsAndSettle(EffectTiming.WhenAttack, damage);

        if (damage.checkFollowAtArea()) {
            useEffectsAndSettle(EffectTiming.WhenAttack, damage);
            if (equipped()) {
                getEquipment().useEffectsAndSettle(EffectTiming.WhenAttack, damage);
            }
        }

        if (damage.checkFollowAtArea() && damage.getTo() instanceof FollowCard)
            useEffectsAndSettle(EffectTiming.WhenBattle, damage);

        if (damage.checkFollowAtArea() && damage.getTo() instanceof FollowCard toFollow)
            toFollow.useEffectsAndSettle(EffectTiming.WhenBattle, damage);

        if (damage.checkFollowAtArea())
            info.damageAttacking(this, target);

        if (equipped())
            expireEquipSettlement();

        info.pushInfo();

    }

    // region 光环
    /** 自身效果 + 场上卡牌提供的效果光环 */
    @Override
    public List<Effect> getEffects(EffectTiming timing) {
        List<Effect> own = super.getEffects(timing);
        List<org.example.game.Aura> auras = activeAuras();
        if (auras.isEmpty()) return own;
        List<Effect> all = new ArrayList<>(own);
        for (org.example.game.Aura aura : auras) {
            if (!aura.isKeyword() && aura.timing() == timing) all.add(aura.effectFor(this));
        }
        return all;
    }

    /** 自身关键词 + 场上卡牌提供的关键词光环 */
    @Override
    public boolean hasKeyword(String k) {
        return super.hasKeyword(k) || activeAuras().stream().anyMatch(a -> k.equals(a.keyword()));
    }

    @Override
    public int countKeyword(String k) {
        return super.countKeyword(k) + (int) activeAuras().stream().filter(a -> k.equals(a.keyword())).count();
    }

    /** 当前对此随从生效的光环（双方场上的卡都可能提供） */
    public List<org.example.game.Aura> activeAuras() {
        if (getInfo() == null || !atArea()) return List.of();
        List<org.example.game.Aura> out = new ArrayList<>();
        for (List<AreaCard> area : List.of(ownerPlayer().getArea(), enemyPlayer().getArea())) {
            for (AreaCard c : area) {
                for (org.example.game.Aura aura : c.getAuras()) {
                    if (aura.appliesTo(this)) out.add(aura);
                }
            }
        }
        return out;
    }

    public void refreshAuraMark() {
        List<org.example.game.Aura> auras = activeAuras();
        auraMark = auras.stream().filter(a -> !a.isKeyword())
            .map(a -> "【" + a.source().getName() + "】" + a.mark())
            .collect(java.util.stream.Collectors.joining("\n"));
        auraKeywords = auras.stream().filter(org.example.game.Aura::isKeyword)
            .map(org.example.game.Aura::keyword).distinct()
            .filter(k -> !super.hasKeyword(k)).collect(java.util.stream.Collectors.toCollection(ArrayList::new));
    }
    // endregion 光环
}
