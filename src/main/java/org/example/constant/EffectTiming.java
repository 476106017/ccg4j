package org.example.constant;

import lombok.Getter;
import org.example.card.AreaCard;
import org.example.card.Card;
import org.example.card.FollowCard;
import org.example.game.Damage;
import org.example.game.GameObj;

import java.util.List;

@Getter
public enum EffectTiming {
    BeginGame("游戏开始时"),

    BeginTurn("回合开始时"),
    EndTurn("回合结束时"),
    BeginTurnAtHand("在手牌上回合开始时"),
    EndTurnAtHand("在手牌上回合结束时"),
    EnemyBeginTurn("敌方回合开始时"),
    EnemyEndTurn("敌方回合结束时"),
    EnemyBeginTurnAtHand("在手牌上敌方回合开始时"),
    EnemyEndTurnAtHand("在手牌上敌方回合结束时"),


    InvocationBegin("瞬念召唤（回合开始时）"),
    InvocationEnd("瞬念召唤（回合结束时）"),
    WhenPlay("我方出牌时",Card.class),
    WhenEnemyPlay("敌方出牌时",Card.class),
    AfterPlay("我方出牌后",Card.class),
    AfterEnemyPlay("敌方出牌后",Card.class),
    Boost("增幅",Card.class,true),

    WhenOtherAttack("友方随从攻击时",Damage.class),// TODO

    WhenAttack("攻击时",Damage.class),
    WhenBattle("交战时",Damage.class),
    WhenLeaderSkill("激励时"),
    BeforeDamaged("受伤前",Damage.class),

    // ————————— 以下是可以通过连锁触发的效果 —————————//


    AfterDamaged("受伤时",Damage.class),
    AfterLeaderDamaged("主战者受伤后",Damage.class),
    AfterEnemyLeaderDamaged("敌方主战者受伤后",Damage.class),
    LeaderHealing("主战者回复时",Damage.class),
    LeaderHealed("主战者回复后",Damage.class),
    WhenCreateCard("生成卡牌时",Card.class),
    WhenAddHand("加入手牌时",List.class),
    WhenAddedToHand("被加入手牌时"),
    WhenDrawn("被抽到时"),
    WhenAddDeck("我方洗入牌堆时",List.class),
    WhenDraw("我方抽牌时",List.class),
    WhenOverDraw("我方超抽时",Integer.class),
    WhenEnemyDraw("敌方抽牌时",List.class),
    WhenEnemyOverDraw("敌方超抽时",Integer.class),
    WhenAbandoned("被弃牌时"),
    WhenAbandon("弃牌时",List.class),
    WhenSummon("我方召唤时",List.class),
    WhenEnemySummon("敌方召唤时",List.class),
    WhenDestroy("我方破坏时",List.class),
    WhenEnemyDestroy("敌方破坏时",List.class),
    WhenRecalled("被召还时",List.class),
    WhenOthersRecall("其他卡牌召还时",List.class),
    Entering("入场时"),
    WhenAtArea("在场时"),
    WhenNoLongerAtArea("不在场时"),
    Leaving("离场时"),
    WhenBackToHand("返回手牌时"),
    Exile("除外时",Card.class),
    DeathRattle("亡语"),
    WhenCostGraveyard("发动死灵术时",Integer.class),
    WhenCostPartyHot("发动派对狂欢时",Integer.class),
    Transmigration("轮回时"),
    Charge("注能", AreaCard.class,true),
    WhenKill("击杀时",FollowCard.class),
    /** 被敌方指定为目标时（敌方出牌指定、敌方随从攻击、敌方主战者技能指定），在效果结算之前触发；参数是发起指定的卡或主战者 */
    WhenTargeted("被指定时", GameObj.class),
    /** 结算完毕后双方战场上都没有随从时（主战者效果，如完美暴怒者） */
    WhenBoardsCleared("双方战场都没有随从时"),

    // 特殊规则事件
    WhenSwapChara("切换时"),

    ;

    private String name;
    private Class paramClass = null;
    private boolean secret = false;
    private boolean enableWhenLeaveArea = false; //TODO

    EffectTiming(String name) {
        this.name = name;
    }
    EffectTiming(String name,Class paramClass) {
        this.name = name;
        this.paramClass = paramClass;
    }
    EffectTiming(String name,Class param,boolean secret) {
        this.name = name;
        this.paramClass = param;
        this.secret = secret;
    }
}
