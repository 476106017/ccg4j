package org.example.game;

import jakarta.websocket.Session;
import lombok.Getter;
import lombok.Setter;
import org.example.card.AreaCard;
import org.example.card.Card;
import org.example.card.FollowCard;
import org.example.constant.CounterKey;
import org.example.constant.EffectTiming;
import org.example.game.dto.LeaderStatusInfo;
import org.example.system.Database;
import org.example.system.util.FunctionN;
import org.example.system.util.Lists;
import org.example.system.util.Msg;

import java.io.Serializable;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.Consumer;
import java.util.function.Predicate;
import java.util.stream.Collectors;

import static org.example.constant.CounterKey.TRANSMIGRATION_NUM;

@Getter
@Setter
public class PlayerInfo implements Serializable {

    transient GameInfo info;

    String name;
    String deckName;
    transient Session session;
    boolean initative;// 先攻
    boolean aiControlled = false;
    boolean shortRope = false;
    // 战吼
    boolean canFanfare = true;
    int hp = 30;
    int hpMax = 30;
    int step = -1; // 0换牌完成 1发现
    int discoverMax = 3; // 发现卡牌数量
    transient Thread discoverThread = null;
    int discoverNum = 0; // 发现卡牌序号
    int ppNum = 0;
    int ppMax = 0;
    int ppLimit = 10;
    int deckMax = 60;
    int handMax = 9;
    int areaMax = 7;
    transient List<Card> deck = new ArrayList<>();
    List<Card> hand = new ArrayList<>();
    Predicate<Card> handPlayable = card -> true;
    List<AreaCard> area = new ArrayList<>();
    transient List<Card> graveyard = new ArrayList<>();
    Integer graveyardCount = 0;// 当墓地消耗时，只消耗计数，不消耗真实卡牌

    Integer deckCount; // 前端展示用
    Integer turnRemainingSeconds; // 回合剩余时间（秒）

    Map<String, Integer> counter = new ConcurrentHashMap<>();// 计数器
    Leader leader;

    List<LeaderStatusInfo> leaderStatuses = new ArrayList<>();

    transient Set<Card> abandon = new HashSet<>();
    List<Card> playedCard = new ArrayList<>();// 本回合使用卡牌计数器

    private static final Map<String, StatusDescriptor> LEADER_STATUS_MAP = Map.of(
            CounterKey.POISON, new StatusDescriptor("中毒", "回合结束时受到伤害"),
            CounterKey.NO_DUPLICATE_DECK, new StatusDescriptor("银月誓约", "你的牌库永远不会有相同的牌：重复的牌加入牌库时，变成一张同费用的其他牌"),
            CounterKey.CHAOS_DISCOVER, new StatusDescriptor("混乱之星", "本局剩余时间内，你的发现效果触发两次，但会随机选择"));

    public void countToGraveyard(int count) {
        graveyardCount = Math.max(0, graveyardCount + count);
    }

    public boolean costGraveyardCountTo(int cost, FunctionN function) {
        if (graveyardCount < cost) {
            info.msg(this.getName() + "没有足够的墓地来发动死灵术！");
            return false;
        }
        countToGraveyard(-cost);
        count(CounterKey.NECROMANCY_NUM, cost);
        info.tempEffectBatch(getAreaFollowsAsGameObj(), EffectTiming.WhenCostGraveyard, cost);
        info.startEffect();
        function.apply();
        return true;
    }

    public boolean costMoreGraveyardCountTo(int costMax, Consumer<Integer> consumer) {
        if (graveyardCount == 0) {
            info.msg(this.getName() + "没有足够的墓地来发动死灵术！");
            return false;
        }
        int cost = Math.min(graveyardCount, costMax);
        countToGraveyard(-cost);
        count(CounterKey.NECROMANCY_NUM, cost);
        info.tempEffectBatch(getAreaFollowsAsGameObj(), EffectTiming.WhenCostGraveyard, cost);
        info.startEffect();
        consumer.accept(cost);
        return true;
    }

    public void setLeader(Leader leader) {
        this.leader = leader;
        info.msg(getName() + "的主战者变成了" + leader.getName());
    }

    // 自动发现并继续同步执行
    public void autoDiscover() {
        while (getStep() > 0) {// 连续发现的，全部自动完成
            setDiscoverNum(0);
            getDiscoverThread().run();// 就用run，不用有并发线程
        }
    }

    // 发现1张牌并执行consumer
    public void discoverCard(Predicate<Card> predicate, Consumer<Card> consumer) {
        List<Card> prototypes = new ArrayList<>(Database.getPrototypeBy(predicate, getDiscoverMax()));
        // 发现的是原型卡，所以回调时要先创造一张它的克隆
        discoverCard(prototypes, consumer);
    }

    // 发现并获得己方现有卡
    public void discoverCard(List<Card> cards, Consumer<Card> consumer) {
        if (cards.isEmpty())
            return;
        // 混乱之星：触发两次，随机选择（不弹窗）。己方现有卡不能重复给，原型卡只有一个选项时给两份
        if (getCount(CounterKey.CHAOS_DISCOVER) > 0) {
            List<Card> options = Lists.randOf(cards, getDiscoverMax());
            List<Card> picks = new ArrayList<>(Lists.randOf(options, Math.min(2, options.size())));
            if (picks.size() == 1 && picks.getFirst().getInfo() == null)
                picks.add(picks.getFirst());
            info.msg(getName() + "的混乱之星：发现效果触发两次，随机选择了"
                    + picks.stream().map(Card::getName).collect(java.util.stream.Collectors.joining("、")));
            picks.forEach(c -> giveDiscovered(c, consumer));
            return;
        }
        if (cards.size() == 1) {
            consumer.accept(cards.getFirst());
            return;
        }
        List<Card> cardsCopy = Lists.randOf(cards, getDiscoverMax());

        // 让玩家选择
        step++;

        Msg.send(getSession(), "discover", cardsCopy);

        discoverThread = new Thread(() -> {
            Card discoverCard;
            if (discoverNum == 0 || cardsCopy.size() < discoverNum)
                discoverCard = Lists.randOf(cardsCopy);
            else
                discoverCard = cardsCopy.get(discoverNum - 1);

            giveDiscovered(discoverCard, consumer);
            step--;
            discoverNum = 0;
        });

    }

    /** 把发现选中的卡交给 consumer：原型卡（未绑定 GameInfo）先复制一份并绑定到当前玩家 */
    private void giveDiscovered(Card discoverCard, Consumer<Card> consumer) {
        if (discoverCard.getInfo() == null) {
            try {
                consumer.accept(discoverCard.copyBy(this));
            } catch (Exception e) {
                // 若复制失败，仍然尝试传原始卡以便出现更明确的错误日志
                consumer.accept(discoverCard);
            }
        } else {
            consumer.accept(discoverCard);
        }
    }

    /** 病态生长：还剩几个自己的回合无法抽牌、PP上限不增长 */
    transient int noDrawTurns = 0;
    /** 本回合（到自己下回合开始前）是否被锁住抽牌 */
    transient boolean drawLocked = false;

    private int weary = 1;// 疲劳

    public int countWeary() {
        return weary++;
    }

    public void wearyDamaged() {
        getLeader().damaged(new Weary(), countWeary());
    }

    public PlayerInfo(GameInfo info, boolean initative) {
        this.info = info;
        this.initative = initative;
    }

    public void refreshLeaderStatuses() {
        List<LeaderStatusInfo> statuses = new ArrayList<>();

        try {
            LEADER_STATUS_MAP.forEach((key, descriptor) -> {
                int value = getCount(key);
                if (value > 0) {
                    statuses.add(LeaderStatusInfo.status(
                            key,
                            descriptor.label(),
                            descriptor.description(),
                            value));
                }
            });

            if (leader != null) {
                try {
                    leader.snapshotAffectingCards().forEach(card -> statuses.add(LeaderStatusInfo.effect(card)));
                } catch (Exception e) {
                    // 如果获取影响卡牌失败，记录错误但不影响游戏继续
                    System.err.println("获取主战者影响卡牌时出错: " + e.getMessage());
                }
            }
        } catch (Exception e) {
            // 如果刷新状态失败，记录错误但不影响游戏继续
            System.err.println("刷新主战者状态时出错: " + e.getMessage());
        }

        leaderStatuses = statuses;
    }

    public PlayerInfo getEnemy() {
        // 按对象本身找另一方：原来按 session 找，双方 session 相同（都为 null 等）时会找错人
        PlayerInfo[] ps = info.getPlayerInfos();
        return ps[0] == this ? ps[1] : ps[0];
    }

    public Integer getCount(String key) {
        return Optional.ofNullable(counter.get(key)).orElse(0);
    }

    public void count(String key) {
        count(key, 1);
    }

    public void clearCount(String key) {
        counter.remove(key);
    }

    public void count(String key, int time) {
        counter.merge(key, time, (a, b) -> Math.max(0, Integer.sum(a, b)));
    }

    public void heal(int hp) {
        Damage heal = new Damage(null, this.getLeader(), hp);
        getLeader().useEffects(EffectTiming.LeaderHealing, heal);

        if (heal.getDamage() > 0) {
            int oldHp = getHp();
            setHp(Math.min(getHpMax(), getHp() + heal.getDamage()));
            if (getHp() > oldHp)// 满血时不刷“回复0点”
                info.msg(this.getName() + "回复" + (getHp() - oldHp) + "点（剩余" + this.getHp() + "点生命值）");
        } else {
            info.msg(this.getName() + "没有回复生命值（剩余" + this.getHp() + "点生命值）");
        }

        // 即使回复量为0，也触发LeaderHealed效果（支持艾拉的祈祷等卡牌）
        getLeader().tempEffects(EffectTiming.LeaderHealed, heal);

    }

    public void addHpMax(int hpMax) {
        setHpMax(getHpMax() + hpMax);
        info.msg(this.getName() + "血上限提升" + hpMax + "（提升后血量上限为" + this.getHpMax() + "）");
    }

    public void addPp(int num) {
        if (num == 0)
            return; // 如果增加值为0，直接返回，不做任何改变
        int pp;
        if (num > 0) {
            pp = Math.min(getPpLimit(), getPpNum() + num);
        } else {
            pp = Math.max(0, getPpNum() + num);
        }
        setPpNum(pp);
    }

    public void addPpMax(int num) {
        if (num == 0) {
            return;
        }
        int currentMax = getPpMax();
        if (num > 0) {
            currentMax = Math.min(getPpLimit(), currentMax + num);
        } else {
            currentMax = Math.max(0, currentMax + num);
        }
        setPpMax(currentMax);
        if (getPpNum() > currentMax) {
            setPpNum(currentMax);
        }
    }

    public void shuffleGraveyard() {
        Collections.shuffle(getGraveyard());
    }

    public boolean burial(FollowCard followCard) {
        if (getArea().size() >= getAreaMax()) {
            info.msg(this.name + "的场上没有足够的空间，葬送失败");
            return false;
        }
        info.msg(this.name + "正在葬送：" + followCard.getName());
        followCard.removeWhenNotAtArea();
        // 以沉默状态出场再死亡：先清掉关键词和全部效果（原来先调 purify，但不在场时 purify 直接返回，
        // 结果入场效果、亡语、复生照样触发）
        followCard.setSilenced(true);
        followCard.getKeywords().clear();
        followCard.getEffects().clear();
        followCard.getAuras().clear();
        followCard.getLeaderAuras().clear();
        followCard.refreshHasAura();
        followCard.addHistory("", "被葬送");
        summon(followCard);
        followCard.death();
        return true;
    }

    public List<Card> steal(int num) {
        info.msg(this.name + "从对手牌堆中偷取了" + num + "张卡牌");
        List<Card> enemyDeck = getEnemy().getDeck();
        int finalNum = Math.min(num, enemyDeck.size());// 真正抽到的牌数

        // 复制成独立列表：之前用 subList 视图，牌堆后续一改动就会让视图失效（ConcurrentModificationException），
        // 而且每次抽牌都会嵌套一层视图
        List<Card> cards = new ArrayList<>(enemyDeck.subList(0, finalNum));
        getEnemy().setDeck(new ArrayList<>(enemyDeck.subList(finalNum,enemyDeck.size())));
        cards.forEach(Card::changeOwner);
        addHand(cards);
        return cards;
    }
    public List<Card> draw(int num){
        if(drawLocked){
            info.msg(this.name+"受病态生长影响，无法抽牌");
            return new ArrayList<>();
        }
        info.msg(this.name+"从牌堆中抽了"+num+"张卡牌");
        Msg.send(getSession(),"draw",num);
        Msg.send(getEnemy().getSession(), "enemyDraw",num);
        int overDraw = num - deck.size();
        int finalNum = num;// 真正抽到的牌数
        if (overDraw > 0) {
            info.msg(this.name + "从牌堆超抽了" + overDraw + "张卡牌");
            Msg.send(getSession(), "overdraw", overDraw);
            Msg.send(getEnemy().getSession(), "enemyOverdraw", overDraw);
            getLeader().getOverDraw().accept(overDraw);
            getLeader().tempEffects(EffectTiming.WhenOverDraw, overDraw);
            getEnemy().getLeader().tempEffects(EffectTiming.WhenEnemyOverDraw, overDraw);
            finalNum = deck.size();
        }
        // 复制成独立列表（原来是 subList 视图，牌堆再变动时抽到的牌列表会抛 ConcurrentModificationException）
        List<Card> cards = new ArrayList<>(deck.subList(0, finalNum));
        deck = new ArrayList<>(deck.subList(finalNum,deck.size()));
        addHand(cards);

        if (getStep() > -1) {
            info.tempEffectBatch(getAreaAsGameObj(), EffectTiming.WhenDraw, cards);
            info.tempEffectBatch(getEnemy().getAreaAsGameObj(), EffectTiming.WhenEnemyDraw, cards);
            cards.forEach(card -> card.tempEffects(EffectTiming.WhenDrawn));
        }

        return cards;
    }

    public Card draw(Predicate<? super Card> condition) {
        List<Card> draws = draw(condition, 1);
        if (draws.size() > 0) {
            return draws.getFirst();
        }
        return null;
    }

    public List<Card> draw(Predicate<? super Card> condition, int num) {
        List<Card> searches = getDeck().stream().filter(condition).limit(num)
                .toList();
        if (searches.isEmpty()) {
            info.msg(getName() + "搜索失败！");
            return searches;
        }
        info.msg(getName() + "搜索到了" + num + "张牌！");
        addHand(searches);
        getDeck().removeAll(searches);
        return searches;
    }

    public void backToDeck(Card cards) {
        if (!addDeck(cards).isEmpty()) {
            hand.remove(cards);
        }
    }

    public void backToDeck(List<Card> cards) {
        List<Card> added = addDeck(cards);
        hand.removeAll(added);
    }

    /** 牌库里是否没有同名的牌 */
    public boolean deckHasNoDuplicates() {
        return getDeck().stream().map(Card::getName).distinct().count() == getDeck().size();
    }

    /**
     * 银月誓约：牌库已有同名牌时，换成一张同费用、本职业或中立、牌库里没有的牌；找不到就不加入（返回 null）
     */
    private Card keepDeckUnique(Card card, java.util.Set<String> names) {
        if (getCount(CounterKey.NO_DUPLICATE_DECK) <= 0 || !names.contains(card.getName())) return card;
        String job = getLeader().getJob();
        List<Card> options = Database.getPrototypeBy(c -> c.getCost() == card.getCost() && !names.contains(c.getName())
                && ("中立".equals(c.getJob()) || c.getJob().equals(job)), 1);
        if (options.isEmpty()) {
            info.msg(getName() + "的银月誓约：牌库里已有" + card.getName() + "，它没有被加入牌库");
            return null;
        }
        Card replaced = options.getFirst().copyBy(this);
        info.msg(getName() + "的银月誓约：牌库里已有" + card.getName() + "，改为加入" + replaced.getName());
        return replaced;
    }

    public void addDeckBottom(Card card) {
        if (getDeck().size() == deckMax)
            return;
        card = keepDeckUnique(card, getDeck().stream().map(Card::getName).collect(Collectors.toSet()));
        if (card == null) return;
        info.msgTo(getEnemy().getSession(), "对手将1张卡放到牌堆底部");
        info.msgTo(getSession(), card.getName() + "被放到牌堆底部");
        getDeck().add(card);
    }

    public List<Card> addDeck(Card card) {
        return addDeck(List.of(card));
    }

    public List<Card> addDeck(List<Card> cards) {
        if (cards.isEmpty()) {
            return Collections.emptyList();
        }

        int deckSize = getDeck().size();
        int availableSlots = Math.max(0, deckMax - deckSize);

        List<Card> cardsToAdd = new ArrayList<>();
        List<Card> overflow = new ArrayList<>();
        java.util.Set<String> names = getDeck().stream().map(Card::getName).collect(Collectors.toSet());

        for (int i = 0; i < cards.size(); i++) {
            Card card = keepDeckUnique(cards.get(i), names);
            if (card == null) continue;
            names.add(card.getName());
            if (i < availableSlots) {
                cardsToAdd.add(card);
            } else {
                overflow.add(card);
            }
        }

        if (!cardsToAdd.isEmpty()) {
            info.tempCardEffectBatch(getAreaAsCard(), EffectTiming.WhenAddDeck);
            info.msgTo(getEnemy().getSession(), "对手将" + cardsToAdd.size() + "张卡洗入牌堆中");
            info.msgTo(getSession(),
                    cardsToAdd.stream().map(GameObj::getName).collect(Collectors.joining("、")) + "被洗入牌堆");
            cardsToAdd.forEach(card -> {
                int index = getDeck().isEmpty() ? 0 : (int) (Math.random() * (getDeck().size() + 1));
                getDeck().add(index, card);
            });
        }

        if (!overflow.isEmpty()) {
            info.msg(getName() + "的牌堆放不下了，多出的" + overflow.size() + "张牌从游戏中除外");
            info.tempCardEffectBatch(overflow, EffectTiming.Exile);
        }

        return cardsToAdd;
    }

    public void addHand(Card card) {
        addHand(List.of(card));
    }

    public void addHand(List<Card> cards) {

        String cardNames = cards.stream().map(Card::getName).collect(Collectors.joining("、"));
        info.msgTo(getSession(), cardNames.isBlank() ? "没有牌" : cardNames + "加入了手牌");
        info.msgTo(getEnemy().getSession(), cards.size() + "张牌加入了对手手牌");
        int cardsSize = cards.size();
        int handSize = hand.size();
        int handTotal = handSize + cardsSize;
        List<Card> successCards;
        if(handTotal > handMax){
            int room = Math.max(0, handMax - handSize);// 手牌已超上限时 room 为 0，避免 subList 负下标
            successCards = new ArrayList<>(cards.subList(0, room));
            info.msg(getName()+"的手牌放不下了，多出的"+(cards.size()-room)+"张牌从游戏中除外！");

            List<Card> exileCards = new ArrayList<>(cards.subList(room, cards.size()));
            info.tempCardEffectBatch(exileCards,EffectTiming.Exile);

        } else {
            successCards = cards;
        }
        hand.addAll(successCards);

        if (getStep() > -1) {
            getLeader().tempEffects(EffectTiming.WhenAddHand, cards);
            successCards.forEach(card -> card.tempEffects(EffectTiming.WhenAddedToHand));
        }

    }

    public void addArea(AreaCard areaCard) {
        addArea(List.of(areaCard));
    }

    public void addArea(List<AreaCard> cards) {
        int i = cards.size() + area.size() - areaMax;
        List<AreaCard> exileCards = new ArrayList<>();
        if (i > 0) {
            exileCards = cards.subList(cards.size() - i, cards.size());
            info.msg(getName() + "的战场放不下了，多出的" + i + "张牌从游戏中除外！");
            info.tempAreaCardEffectBatch(exileCards, EffectTiming.Exile);
        }
        cards.forEach(areaCard -> {// 加入战场时初始化攻击数
            if (areaCard instanceof FollowCard followCard) {
                followCard.setTurnAge(0);
                followCard.setTurnAttack(0);
            }
        });
        getArea().addAll(cards);
        getArea().removeAll(exileCards);
        info.tempAreaCardEffectBatch(cards, EffectTiming.WhenAtArea);
    }

    public void addGraveyard(Card card) {
        addGraveyard(List.of(card));
    }

    public void addGraveyard(List<Card> cards) {
        String cardNames = cards.stream().map(Card::getName).collect(Collectors.joining("、"));
        if (cards.size() < 10)
            info.msgTo(getSession(), cardNames + "加入了墓地");
        else
            info.msgTo(getSession(), cards.size() + "张牌加入了墓地");
        info.msgTo(getEnemy().getSession(), cards.size() + "张牌加入了对手墓地");
        graveyardCount += cards.size();
        graveyard.addAll(cards);
    }

    // 卡牌的快照。用来循环（原本卡牌List可以随便删）
    public List<AreaCard> getAreaCopy() {
        return new ArrayList<>(getArea());
    }

    public List<Card> getHandCopy() {
        return new ArrayList<>(getHand());
    }

    public List<Card> getDeckCopy() {
        return new ArrayList<>(getDeck());
    }

    public List<Card> getGraveyardCopy() {
        return new ArrayList<>(getGraveyard());
    }

    public List<Card> getGraveyardBy(Predicate<Card> p) {
        return getGraveyard().stream().filter(p).toList();
    }

    public List<FollowCard> getHandFollows() {
        return getHand().stream().filter(card -> card instanceof FollowCard)
                .map(card -> (FollowCard) card).toList();
    }

    public List<Card> getHandBy(Predicate<Card> p) {
        return getHand().stream().filter(p).toList();
    }

    public List<Card> getDeckBy(Predicate<Card> p) {
        return getDeck().stream().filter(p).toList();
    }

    public List<GameObj> getHandAsGameObj() {
        return getHand().stream().map(i -> (GameObj) i).toList();
    }

    public List<GameObj> getHandAsGameObjBy(Predicate<Card> p) {
        return getHand().stream().filter(p).map(i -> (GameObj) i).toList();
    }

    public List<AreaCard> getAreaBy(Predicate<AreaCard> p) {
        return getArea().stream().filter(p).toList();
    }

    public List<Card> getAreaAsCard() {
        return getArea().stream()
                .map(areaCard -> (Card) areaCard)
                .toList();
    }

    public List<GameObj> getAreaAsGameObj() {
        return getArea().stream()
                .map(areaCard -> (GameObj) areaCard)
                .toList();
    }

    public List<GameObj> getAreaAsGameObjBy(Predicate<AreaCard> p) {
        return getArea().stream()
                .filter(p)
                .map(areaCard -> (GameObj) areaCard)
                .toList();
    }

    public List<FollowCard> getAreaFollowsAsFollow() {
        return getArea().stream()
                .filter(areaCard -> areaCard instanceof FollowCard)
                .map(areaCard -> (FollowCard) areaCard)
                .toList();
    }

    public FollowCard getDeckRandomFollow() {
        List<FollowCard> areaCards = getDeck().stream()
                .filter(card -> card instanceof FollowCard)
                .map(card -> (FollowCard) card)
                .toList();
        return Lists.randOf(areaCards);
    }

    /** 随机一个友方随从，排除 except（战吼时自己已经在场上，“随机友方随从”不能选到自己） */
    public FollowCard getAreaRandomFollowExcept(AreaCard except) {
        List<AreaCard> areaCards = getArea().stream()
                .filter(areaCard -> areaCard instanceof FollowCard && areaCard != except)
                .toList();
        return (FollowCard) Lists.randOf(areaCards);
    }

    public AreaCard getAreaRandomFollow() {
        List<AreaCard> areaCards = getArea().stream()
                .filter(areaCard -> areaCard instanceof FollowCard)
                .toList();
        return Lists.randOf(areaCards);
    }

    public FollowCard getHandRandomFollow() {
        List<FollowCard> areaCards = getHand().stream()
                .filter(card -> card instanceof FollowCard)
                .map(card -> (FollowCard) card)
                .toList();
        return Lists.randOf(areaCards);
    }

    public AreaCard getAreaRandomGuardFollow() {
        List<AreaCard> areaCards = getArea().stream()
                .filter(areaCard -> areaCard instanceof FollowCard followCard
                        && followCard.hasKeyword("守护"))
                .toList();
        return Lists.randOf(areaCards);
    }

    public List<AreaCard> getAreaFollows() {
        return getAreaFollows(true);
    }

    public List<AreaCard> getAreaFollows(boolean ignoreGuard) {
        if (ignoreGuard)
            return getArea().stream()
                    .filter(areaCard -> areaCard instanceof FollowCard)
                    .toList();
        else {
            List<AreaCard> guards = getArea().stream()
                    .filter(areaCard -> areaCard instanceof FollowCard followCard && followCard.hasKeyword("守护"))
                    .toList();
            if (guards.isEmpty())// 没有守护随从，则返回全部随从
                return getAreaFollows(true);
            return guards;// 有守护随从则返回
        }
    }

    public List<AreaCard> getAreaFollowsBy(Predicate<FollowCard> p) {
        return getArea().stream()
                .filter(areaCard -> areaCard instanceof FollowCard followCard && p.test(followCard))
                .toList();
    }

    public List<FollowCard> getAreaCanAttackFollows() {
        List<FollowCard> shogoFollows = getAreaFollowsAsFollowBy(followCard -> followCard.hasKeyword("守护"));
        if (!shogoFollows.isEmpty())
            return shogoFollows;

        return getAreaFollowsAsFollow();
    }

    public List<FollowCard> getAreaFollowsAsFollowBy(Predicate<FollowCard> p) {
        return getArea().stream()
                .filter(areaCard -> areaCard instanceof FollowCard followCard && p.test(followCard))
                .map(areaCard -> (FollowCard) areaCard)
                .toList();
    }

    public List<Card> getAreaFollowsAsCardBy(Predicate<FollowCard> p) {
        return getArea().stream()
                .filter(areaCard -> areaCard instanceof FollowCard followCard && p.test(followCard))
                .map(areaCard -> (Card) areaCard)
                .toList();
    }

    public List<GameObj> getAreaFollowsAsGameObj() {
        return getArea().stream()
                .filter(areaCard -> areaCard instanceof FollowCard)
                .map(areaCard -> (GameObj) areaCard)
                .toList();
    }

    public List<GameObj> getAreaFollowsAsGameObjBy(Predicate<FollowCard> p) {
        return getArea().stream()
                .filter(areaCard -> areaCard instanceof FollowCard followCard && p.test(followCard))
                .map(areaCard -> (GameObj) areaCard)
                .toList();
    }

    public void recall(int n) {
        recall(n, follow -> {
        });
    }

    public void recall(int n, Consumer<FollowCard> callback) {
        info.msg(getName() + "发动亡灵召还（" + n + "）！");
        Optional<FollowCard> follow = getGraveyard().stream()
                .filter(card -> card instanceof FollowCard && card.getCost() <= n)
                .map(card -> (FollowCard) card)
                .sorted(Comparator.comparingInt(Card::getCost).reversed())
                .findFirst();
        follow.ifPresent(this::recall);
        if (follow.isEmpty()) {
            info.msg(getName() + "发动亡灵召还（" + n + "）失败了，没有召唤任何随从！");
        } else {
            callback.accept(follow.get());
        }
    }

    public void recall(List<AreaCard> recalledCards) {
        info.msg(getName() + "发动亡灵召还！");
        recalledCards.forEach(areaCard -> {
            areaCard.removeWhenNotAtArea();
            if (areaCard instanceof FollowCard followCard)
                followCard.setHp(followCard.getMaxHp());
        });
        List<AreaCard> areaCopy = getAreaCopy();// 召还前的场上卡牌
        summon(recalledCards);
        info.tempAreaCardEffectBatch(recalledCards, EffectTiming.WhenRecalled);
        info.tempAreaCardEffectBatch(areaCopy, EffectTiming.WhenOthersRecall, recalledCards);
    }
    public void recall(AreaCard areaCard){
        if (areaCard == null) return;
        recall(List.of(areaCard));
    }

    public void abandon(int num) {
        abandon(Lists.randOf(getHandCopy(), num));
    }
    public void abandon(Card card){
        if (card == null) return;
        abandon(List.of(card));
    }

    public void abandon(List<Card> cards) {
        info.msg(getName() + "舍弃了" + cards.size() + "张卡牌！");
        getHand().removeAll(cards);
        addGraveyard(cards);
        abandon.addAll(cards);
        info.tempCardEffectBatch(cards, EffectTiming.WhenAbandoned);
        info.tempAreaCardEffectBatch(getAreaCopy(), EffectTiming.WhenAbandon, cards);
    }

    public void hire(Predicate<AreaCard> predicate) {
        hire(predicate, 1);
    }

    public void hire(Predicate<AreaCard> predicate, int n) {

        List<AreaCard> cards = getDeckBy(card -> card instanceof AreaCard areaCard && predicate.test(areaCard))
                .stream().map(p -> (AreaCard) p).toList();
        if (!cards.isEmpty()) {
            List<AreaCard> prepareToHire = cards.subList(0, Math.min(cards.size(), n));

            prepareToHire.forEach(Card::removeWhenNotAtArea);
            summon(prepareToHire);
        } else {
            info.msg("招募失败！");
        }
    }

    public void hire(Predicate<AreaCard> predicate, Consumer<AreaCard> consumer) {
        List<AreaCard> cards = getDeckBy(card -> card instanceof AreaCard areaCard && predicate.test(areaCard))
                .stream().map(p -> (AreaCard) p).toList();
        if (!cards.isEmpty()) {
            AreaCard hireCard = cards.getFirst();

            hireCard.removeWhenNotAtArea();
            summon(hireCard);
            consumer.accept(hireCard);
        } else {
            info.msg("招募失败！");
        }
    }

    public void summon(AreaCard summonedCard) {
        summon(List.of(summonedCard));
    }

    public void summon(List<AreaCard> summonedCards) {
        String cardsStr = summonedCards.stream().map(AreaCard::getName).collect(Collectors.joining("、"));
        info.msg(getName() + "召唤了" + summonedCards.stream().map(AreaCard::getId).collect(Collectors.joining("、")));
        // 召唤到谁的场上就归谁：卡牌如果用错了创建方（比如给对手召唤却用自己的 createCard），
        // 归属和所在战场不一致，引擎会认为它“不在场”，伤害、效果都对它无效
        int me = info.getPlayerInfos()[0] == this ? 0 : 1;
        for (AreaCard c : summonedCards) {
            if (c.owner != me) {
                c.owner = me;
            }
        }
        addArea(summonedCards);
        info.useAreaCardEffectBatch(summonedCards, EffectTiming.Entering);

        List<AreaCard> areaCards = getAreaBy(areaCard -> !summonedCards.contains(areaCard));
        info.useAreaCardEffectBatch(areaCards, EffectTiming.WhenSummon, summonedCards);
        getLeader().useEffects(EffectTiming.WhenSummon, summonedCards);

        List<AreaCard> enemyAreaCards = getEnemy().getAreaBy(areaCard -> !summonedCards.contains(areaCard));
        info.useAreaCardEffectBatch(enemyAreaCards, EffectTiming.WhenEnemySummon, summonedCards);
        getEnemy().getLeader().useEffects(EffectTiming.WhenEnemySummon, summonedCards);
    }

    public void transmigration(Predicate<? super Card> predicate, int num) {
        shuffleGraveyard();
        List<Card> cards = getGraveyardCopy().stream().filter(predicate).limit(num).toList();
        if (cards.isEmpty()) {
            info.msg("没有符合要求的牌，轮回失败！");
            return;
        }
        getGraveyard().removeAll(cards);
        addDeck(cards);
        info.msgTo(getSession(), cards.stream().map(GameObj::getName).collect(Collectors.joining("、")) + "轮回到了牌堆中");
        info.msg(getName() + "的" + cards.size() + "张牌轮回了");
        info.tempCardEffectBatch(cards, EffectTiming.Transmigration);
        count(TRANSMIGRATION_NUM, cards.size());
    }

    @Getter
    @Setter
    public static class Weary extends GameObj {

        private String name = "疲劳";
    }

    private record StatusDescriptor(String label, String description) {
    }
}
