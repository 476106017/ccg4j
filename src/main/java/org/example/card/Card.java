package org.example.card;

import lombok.Getter;
import lombok.Setter;
import org.example.constant.CardRarity;
import org.example.constant.EffectTiming;
import org.example.game.GameObj;
import org.example.game.Play;
import org.example.game.PlayerInfo;
import org.example.system.util.Msg;

import java.io.Serializable;
import java.util.*;
import java.util.stream.Collectors;

import static org.example.constant.CounterKey.*;
import static org.example.system.Database.getPrototype;

@Getter
@Setter
public abstract class Card extends GameObj implements Serializable {
    public static final int SLOT = 1;
    public static final int APPOSITION = 3;

    private transient GameObj parent = null;
    /** 这张卡在本局里的经历（被谁+x/+x、获得关键词、沉默、受伤……），悬停时客户端显示在大图下方 */
    private List<String> history = new ArrayList<>();

    // region 基础属性：初始值来自 @CardInfo，对局中可被修改
    protected String name = "";
    protected String job = "";
    protected List<String> race = new ArrayList<>();
    protected CardRarity rarity = CardRarity.BRONZE;
    protected Integer cost = 0;
    protected String mark = "";
    protected String subMark = "";

    {
        CardInfo ci = getClass().getAnnotation(CardInfo.class);
        if (ci != null) {
            name = ci.name();
            job = ci.job();
            race = new ArrayList<>(List.of(ci.race()));
            rarity = ci.rarity();
            cost = ci.cost();
            mark = ci.mark();
            subMark = ci.subMark();
        }
    }
    // endregion
    /** 灵魂绑定对象的 id（前端画连线用）；不是灵魂绑定卡时为 null */
    private Integer soulBindId = null;

    /** 种族含“灵魂绑定”时记下创造者 id，供前端在手牌和场上绑定对象之间连线 */
    public void refreshSoulBind(){
        soulBindId = (parent != null && getRace() != null && getRace().contains("灵魂绑定")) ? parent.id : null;
    }

    protected void checkInfoBound(String operation) {
        if (getInfo() == null) {
            throw new IllegalStateException(
                    String.format("Cannot perform %s on unbound card prototype %s",
                            operation, getClass().getSimpleName()));
        }
    }

    public void changeParent(GameObj obj) {
        info.msg(getNameWithOwner() + "的创造者被变更为：" + obj.getName());
        this.parent = obj;
        refreshSoulBind();
    }

    private Map<String, Integer> counter = new HashMap<>();

    private List<String> keywords = new ArrayList<>();

    private boolean upgrade = false;

    private boolean canPlay = false;
    
    private String subMarkStr = "";

    public void upgrade() {
        if (isUpgrade())
            return;
        info.msg(getNameWithOwner() + "进化了！");
        setUpgrade(true);
    }

    public boolean hasRace(String k) {
        return getRace().contains(k);
    }

    public String getKeywordStr() {
        Map<String, Long> count = keywords.stream()
                .collect(Collectors.groupingBy(k -> k, Collectors.counting()));
        List<String> keywordWithCount = new ArrayList<>();
        count.forEach(((k, v) -> {
            if (v.intValue() == 1)
                keywordWithCount.add(k);
            else
                keywordWithCount.add(k + "(" + v + ")");
        }));
        return String.join(" ", keywordWithCount);
    }

    /** 记一条历史：有来源时写“来源+withSource”（如“火球术对其造成6点伤害”），否则写 noSource */
    public void addHistory(String withSource, String noSource) {
        addHistory(info == null ? null : info.currentSource(), withSource, noSource);
    }

    /** 费用被改动时，记下是谁改的 */
    public void setCost(Integer cost) {
        if (this.cost != null && cost != null && !this.cost.equals(cost)) noteInfluence();
        this.cost = cost;
    }

    /**
     * 被卡牌效果直接改了数值（变为6/7、费用翻倍……）：不描述具体变化，只记来源卡的名字。
     * 只记场上和手牌里的卡（刚创建出来的衍生物不记）；同一来源连续改动只记一次。
     */
    protected void noteInfluence() {
        if (info == null) return;
        GameObj src = info.currentSource();
        if (src == null || src == this) return;
        if (!(atArea() || atHand())) return;
        if (!history.isEmpty() && history.getLast().startsWith(src.getName())) return;
        addHistory(src, "影响了它", "");
    }

    public void addHistory(GameObj src, String withSource, String noSource) {
        if (info == null) return;
        history.add(src == null || src == this ? noSource : src.getName() + withSource);
        if (history.size() > 30) history.removeFirst();
    }

    public void addKeyword(String k) {
        checkInfoBound("addKeyword");
        info.msg(getNameWithOwner() + "获得了【" + k + "】");
        addHistory("使其获得【" + k + "】", "获得【" + k + "】");
        getKeywords().add(k);
    }

    public void addKeywordN(String k, int n) {
        checkInfoBound("addKeywordN");
        info.msg(getNameWithOwner() + "获得了" + n + "层【" + k + "】");
        addHistory("使其获得" + n + "层【" + k + "】", "获得" + n + "层【" + k + "】");
        for (int i = 0; i < n; i++) {
            getKeywords().add(k);
        }
    }

    public void addKeywords(List<String> ks) {
        if (ks.isEmpty())
            return;
        checkInfoBound("addKeywords");
        info.msg(getNameWithOwner() + "获得了【" + String.join("】【", ks) + "】");
        addHistory("使其获得【" + String.join("】【", ks) + "】", "获得【" + String.join("】【", ks) + "】");
        getKeywords().addAll(ks);
    }

    public boolean hasKeyword(String k) {
        return getKeywords().contains(k);
    }

    public int countKeyword(String k) {
        return (int) getKeywords().stream().filter(p -> p.equals(k)).count();
    }

    public void removeKeywords(List<String> ks) {
        ks.forEach(this::removeKeyword);
    }

    public void removeKeyword(String k) {
        getKeywords().stream()
                .filter(keyword -> keyword.equals(k))
                .findFirst()
                .ifPresent(s -> {
                    getKeywords().remove(s);
                    if (hasKeyword(s))
                        info.msg(getNameWithOwner() + "失去了1层【" + k + "】");
                    else
                        info.msg(getNameWithOwner() + "失去了【" + k + "】");
                });
    }

    public void removeKeyword(String k, int n) {
        List<String> keys = getKeywords().stream()
                .filter(keyword -> keyword.equals(k)).toList();
        if (keys.size() > 0) {
            int min = Math.min(n, keys.size());
            for (int i = 0; i < min; i++) {
                getKeywords().remove(keys.get(i));
            }
            info.msg(getNameWithOwner() + "失去了" + min + "层【" + k + "】");
        }
    }

    public void removeKeywordAll(String k) {
        List<String> keys = getKeywords().stream()
                .filter(keyword -> keyword.equals(k)).toList();
        if (keys.size() > 0) {
            info.msg(getNameWithOwner() + "失去了" + keys.size() + "层【" + k + "】");
            getKeywords().removeAll(keys);
        }
    }

    public String getNameWithOwnerWithPlace() {
        String place;
        if (atArea())
            place = "战场上";
        else if (atHand())
            place = "手牌中";
        else if (atGraveyard())
            place = "墓地里";
        else if (atDeck())
            place = "牌堆中";
        else
            place = "被除外";

        return ownerPlayer().getName() + place + "的" + getName();
    }

    private Play play = null;

    public abstract String getType();

    public void addCost(Integer cost) {
        setCost(Math.max(0, getCost() + cost));
        info.msg(getNameWithOwner() + "的费用变成了" + getCost());

        // Notify frontend for Spellboost animation if cost is reduced (typical boost
        // effect)
        // and card is in hand.
        if (cost < 0 && atHand()) {
            // Find index of card in hand (0-based)
            int index = ownerPlayer().getHand().indexOf(this);
            if (index != -1) {
                // Send custom message to trigger animation
                // Channel: "spellboost", Data: index
                Msg.send(ownerPlayer().getSession(), "spellboost", index);
            }
        }
    }

    // 获取攻击力（仅随从卡有值，其他卡返回null需要包装类型）
    public Integer getAtkAsInteger() {
        return this instanceof FollowCard followCard ? followCard.getAtk() : null;
    }

    // 获取生命值（仅随从卡有值，其他卡返回null需要包装类型）
    public Integer getHpAsInteger() {
        return this instanceof FollowCard followCard ? followCard.getHp() : null;
    }

    public List<Card> where() {
        if (atArea())
            return ownerPlayer().getAreaAsCard();
        if (atGraveyard())
            return ownerPlayer().getGraveyard();
        if (atHand())
            return ownerPlayer().getHand();
        if (atDeck())
            return ownerPlayer().getDeck();
        return null;
    }

    public void removeWhenNotAtArea() {
        if (where() == null || atArea())
            return;
        if (atGraveyard() && this instanceof FollowCard followCard)
            followCard.setHp(followCard.getMaxHp());// 移出墓地时回满生命值
        where().remove(this);
    }

    public void removeWhenAtArea() {
        if (atArea() && this instanceof AreaCard areaCard) {

            List<AreaCard> area = ownerPlayer().getArea();
            areaCard.setLeaveIndex(area.indexOf(this));
            area.remove(this);
            areaCard.useEffects(EffectTiming.WhenNoLongerAtArea);

            // 处理灵魂绑定：当创造此卡的卡牌离开战场，舍弃手牌中的灵魂绑定卡片
            List<Card> soulBoundCards = ownerPlayer().getHandCopy().stream()
                    .filter(card -> {
                        boolean hasSoulBound = card.getRace().contains("灵魂绑定");
                        boolean isCreatedByThis = card.getParent() == this;
                        return hasSoulBound && isCreatedByThis;
                    })
                    .toList();

            if (!soulBoundCards.isEmpty()) {
                ownerPlayer().getHand().removeAll(soulBoundCards);
                getInfo().exile(soulBoundCards);
                getInfo().msg(getNameWithOwner() + "离开战场，" + soulBoundCards.size() + "张灵魂绑定卡从手牌中除外");
            }
        }
    }

    public boolean atArea() {
        return ownerPlayer().getArea().contains(this);
    }

    public boolean atGraveyard() {
        return ownerPlayer().getGraveyard().contains(this);
    }

    public boolean atHand() {
        return ownerPlayer().getHand().contains(this);
    }

    public boolean atDeck() {
        return ownerPlayer().getDeck().contains(this);
    }

    public void count(){
        count(DEFAULT,1);
    }

    public void count(int time) {
        count(DEFAULT, time);
    }

    public Integer getCount() {
        return Optional.ofNullable(counter.get(DEFAULT)).orElse(0);
    }

    public Integer getCount(String key) {
        return Optional.ofNullable(counter.get(key)).orElse(0);
    }

    public void count(String key) {
        count(key, 1);
    }

    public void clearCount() {
        counter.remove(DEFAULT);
    }

    public void clearCount(String key) {
        counter.remove(key);
    }

    public void count(String key, int time) {
        counter.merge(key, time, Integer::sum);
        if ("BOOST".equals(key)) {
            setSubMarkStr("增幅: " + getCount("BOOST"));
        }
    }

    public Card copy() {
        return copyBy(ownerPlayer());
    }

    public Card copyBy(PlayerInfo player) {
        // 当从原型复制时（原型可能没有绑定到任何 GameInfo），避免调用 createCard（会访问 this.info）
        Card card;
        try {
            card = createInstance();
        } catch (Exception e) {
            e.printStackTrace();
            throw new RuntimeException(e);
        }

        // 将新卡牌绑定到指定玩家的上下文
        card.setParent(player.getLeader());
        card.setInfo(player.getInfo());
        card.setOwner(player.getInfo().getPlayerInfos()[0]==player?0:1);
        // 和 createCard 一样要执行 init()：出牌效果、亡语、各种时机效果都是在 init() 里注册的。
        // 原来漏了这一步，所有“复制”出来的卡（如月光指引发现的复制品）打出后都没有任何效果
        card.init();

        card.setKeywords(new ArrayList<>(getKeywords()));
        if (this instanceof FollowCard followCard && card instanceof FollowCard followCardCopy) {
            followCardCopy.setAtk(followCard.getAtk());
            followCardCopy.setMaxHp(followCard.getMaxHp());
            followCardCopy.setHp(followCard.getHp());
        }
        Object counter = ((HashMap) getCounter()).clone();
        card.setCounter((Map) counter);
        return card;
    }

    /** 隐藏卡：不进随机套牌、发现和随机生成的卡池（见 {@link HiddenCard}） */
    public boolean isHidden(){
        return HiddenCards.isHidden(getClass());
    }

    /** 抉择卡：某个选项是否需要目标（例如“破坏所有随从”的选项不用选目标） */
    public boolean choiceNeedsTarget(int choice){
        return true;
    }

    public Card prototype(){
        try {
            return getPrototype(getClass());
        } catch (Exception e) {
            throw new RuntimeException(e);
        }
    }

    public void addToName(String add) {
        setName(getName() + add);
    }

    public boolean isRealName() {
        return getName().equals(prototype().getName());
    }

    public void exposeRealName() {
        if (!isRealName()) {
            info.msg(getNameWithOwner() + "改名为" + prototype().getName());
            setName(prototype().getName());
        }
    }

    public void play(List<GameObj> targets,int choice){
        if(!ownerPlayer().getHandPlayable().test(this)){
            Msg.warn(ownerPlayer().getSession(), "由于限制，目前无法使用这张卡牌！");
            return;
        }
        if (ownerPlayer().getPpNum() < getCost()) {
            Msg.warn(ownerPlayer().getSession(),
                    "你没有足够的PP来使用该卡牌！(PP:" + ownerPlayer().getPpNum() + ", Cost:" + getCost() + ")");
            return;
        }

        FollowCard equipmentTarget = null;
        if (this instanceof EquipmentCard) {
            if (targets.size() != 1 || !(targets.get(0) instanceof FollowCard target)) {
                Msg.warn(ownerPlayer().getSession(), "无法使用装备卡！");
                return;
            }
            equipmentTarget = target;
        }

        info.msg(ownerPlayer().getName() + "使用了" + getName());

        // region 消耗PP
        int ppNum = ownerPlayer().getPpNum() - getCost();
        ownerPlayer().setPpNum(ppNum);
        ownerPlayer().count(ALL_COST, getCost());
        if (this instanceof SpellCard) ownerPlayer().count(SPELL_COST_ALL, getCost());
        // endregion 消耗PP

        // region 在使用卡牌造成任何影响前，先计算使用时
        ownerLeader().useEffects(EffectTiming.WhenPlay, this);
        enemyLeader().useEffects(EffectTiming.WhenEnemyPlay, this);
        ownerPlayer().getAreaCopy().forEach(areaCard -> areaCard.useEffects(EffectTiming.WhenPlay, this));
        enemyPlayer().getAreaCopy().forEach(areaCard -> areaCard.useEffects(EffectTiming.WhenEnemyPlay, this));
        // endregion 在使用卡牌造成任何影响前，先计算使用时

        // 被指定的敌方随从先触发“被指定时”，再结算卡牌效果
        for (GameObj t : targets) {
            if (t instanceof FollowCard f) f.targetedBy(this);
        }

        ownerPlayer().getHand().remove(this);
        // region 驻场卡召唤到场上(装备卡装备给随从)，法术卡丢到墓地
        if (this instanceof AreaCard areaCard) {
            if (this instanceof EquipmentCard equipmentCard) {
                equipmentTarget.equip(equipmentCard);
            } else {
                ownerPlayer().summon(areaCard);
            }
        } else if (this instanceof SpellCard spellCard) {
            if (spellCard.hasKeyword("灵魂绑定")) {
                Msg.send(ownerPlayer().getSession(), "灵魂绑定！");
                ownerPlayer().addHand(this);
            } else {
                ownerPlayer().getGraveyard().add(this);
                ownerPlayer().countToGraveyard(1);
            }
        }
        // endregion

        // region 发动卡牌效果
        info.pushSource(this);
        try {
        if (getPlay() != null) {
            // 没有可选择目标时不发动效果
            if(getPlay().targetNum()>0 && targets.isEmpty() && choiceNeedsTarget(choice)){
                info.msg(getNameWithOwner() + "因为没有目标而无法发动效果！");
            }else {
                if (this instanceof AreaCard) {
                    // 驻场卡的使用效果就是战吼；被封印战吼（如萨贝里安）时不发动。
                    // 原来两个分支都会执行效果，封印战吼形同虚设
                    if (ownerPlayer().isCanFanfare()) {
                        info.msg(getNameWithOwner() + "发动战吼");
                        getPlay().effect().accept(choice,targets);
                    } else {
                        info.msg(getNameWithOwner() + "的战吼被封印，无法发动！");
                    }
                } else
                    getPlay().effect().accept(choice,targets);
            }
        }
        } finally {
            info.popSource(this);
        }
        // endregion 发动卡牌效果

        // 触发手牌上全部增幅效果
        String boostCards = ownerPlayer().getHandCopy().stream().map(card -> card.getEffects(EffectTiming.Boost))
                .flatMap(Collection::stream)
                .filter(boost -> boost.getCanEffect().test(this))
                .map(effect -> {
                    effect.getEffect().accept(this);
                    return effect.getOwnerObj().getId();
                }).collect(Collectors.joining("、"));
        if (!boostCards.isEmpty()) {
            Msg.send(ownerPlayer().getSession(), boostCards + "发动增幅效果");
        }

        ownerPlayer().count(PLAY_NUM);
        ownerPlayer().count(PLAY_NUM_ALL);
        ownerPlayer().getPlayedCard().add(this);

        // region 计算使用后
        ownerLeader().useEffects(EffectTiming.AfterPlay, this);
        enemyLeader().useEffects(EffectTiming.AfterEnemyPlay, this);
        ownerPlayer().getAreaCopy().forEach(areaCard -> areaCard.useEffects(EffectTiming.AfterPlay, this));
        enemyPlayer().getAreaCopy().forEach(areaCard -> areaCard.useEffects(EffectTiming.AfterEnemyPlay, this));
        // endregion 计算使用后
        info.startEffect();
        info.pushInfo();

    }

    public Card createInstance() throws Exception {
        return this.getClass().getDeclaredConstructor().newInstance();
    }

}
