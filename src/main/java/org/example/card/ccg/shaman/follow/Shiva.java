package org.example.card.ccg.shaman.follow;

import lombok.Getter;
import lombok.Setter;
import org.example.card.AreaCard;
import org.example.card.Card;
import org.example.card.FollowCard;
import org.example.card._derivant.Derivant;
import org.example.constant.EffectTiming;
import org.example.game.Effect;
import org.example.game.GameObj;
import org.example.game.Play;
import org.example.system.util.Lists;

import java.util.List;

import static org.example.constant.CounterKey.NECROMANCY_NUM;
import org.example.constant.CardRarity;

@Getter
@Setter
public class Shiva extends FollowCard {

   private CardRarity rarity = CardRarity.BRONZE;
    private String name = "湿婆";
    private Integer cost = 8;
    private int atk = 5;
    private int hp = 13;
    private String job = "萨满";
    private List<String> race = Lists.ofStr();
    private String mark = """
        我方洗入牌堆时：随机破坏1个敌方随从，洗入1张湿婆，抽1张牌，重复X次，然后使X+1
        战吼：将1张牌洗入牌堆
        """;
    public String subMark = "X等于{}";
    private transient int lastTriggerTurn = -1;
    public String getSubMark() {
        return subMark.replaceAll("\\{}",getCount()+"");
    }

    public void init() {
        setMaxHp(getHp());
        count();
        addEffects((new Effect(this,this, EffectTiming.WhenAddDeck, obj->{
            // 每只湿婆每回合最多触发一次：它自己“洗入1张湿婆”又会触发“我方洗入牌堆时”，
            // 原来无限连锁（实测一局刷出 7GB 日志、服务器卡死）
            final int turnKey = info.getTurn() * 2 + info.getTurnPlayer();
            if (lastTriggerTurn == turnKey) return;
            lastTriggerTurn = turnKey;
            final Integer x = getCount();
            for (int i = 0; i < x; i++) {
                if(!atArea()) break;
                final AreaCard follow = enemyPlayer().getAreaRandomFollow();
                if(follow!=null){
                    destroy(follow);
                }
                ownerPlayer().addDeck(createCard(Shiva.class));
                ownerPlayer().draw(1);
            }
            count();// 描述中的“然后使X+1”，原来没有实现
        })));
        setPlay(new Play(
            ()->ownerPlayer().getHandAsGameObjBy(card -> card!=this ),
            false,
            target->{
                if(target==null)return;
                if(target instanceof Card card) {
                    ownerPlayer().backToDeck(card);
                }
            }));
    }
}
