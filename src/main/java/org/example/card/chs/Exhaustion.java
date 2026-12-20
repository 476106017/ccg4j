package org.example.card.chs;

import lombok.Getter;
import lombok.Setter;
import org.example.card.AreaCard;
import org.example.card.CardInfo;
import org.example.card.FollowCard;
import org.example.card.SpellCard;
import org.example.constant.CardRarity;
import org.example.constant.EffectTiming;
import org.example.game.Effect;
import org.example.game.Leader;
import org.example.game.Play;

import java.util.List;
import java.util.function.Consumer;

/** 疲竭（r/customhearthstone，原版为暗影学派法术，本游戏归入主教） */
@Getter
@Setter
@CardInfo(
    name = "疲竭",
    job = "主教",
    rarity = CardRarity.GOLD,
    cost = 5,
    mark = """
        你的主战者技能变为“被动：每回合第一个被召唤的随从，将其沉默”
        """
)
public class Exhaustion extends SpellCard {

    public void init() {
        setPlay(new Play(() -> {
            Leader old = ownerLeader();
            ExhaustedLeader leader = new ExhaustedLeader();
            leader.setOwner(owner);
            leader.setInfo(info);
            // 主战者本身不变，只换技能：沿用名字、职业、说明、超抽效果，以及已挂在主战者身上的效果
            leader.setName(old.getName());
            leader.setJob(old.getJob());
            leader.setMark(old.getMark());
            leader.setOverDrawMark(old.getOverDrawMark());
            leader.setOverDraw(old.getOverDraw());
            leader.getEffects().addAll(old.getEffects());
            leader.getAffectingCards().addAll(old.getAffectingCards());
            leader.init();
            ownerPlayer().setLeader(leader);
        }));
    }

    /** 技能被替换成被动的主战者 */
    @Getter
    @Setter
    public static class ExhaustedLeader extends Leader {
        private String name = "主战者";
        private String job = "中立";
        private String mark = "";
        private String overDrawMark = "";
        private String skillName = "疲竭";
        private String skillMark = "被动：每回合第一个被召唤的随从，将其沉默";
        /** 上次沉默发生在第几回合（双方各自的回合都算一回合） */
        private transient int silencedTurn = -1;
        private int skillCost = 0;

        @Override
        public boolean isCanUseSkill() {
            return false;// 被动技能，永远不能主动使用
        }

        @Override
        public void setCanUseSkill(boolean canUseSkill) {
            // 推送给客户端的是字段本身，所以字段也要保持 false（回合开始会尝试重置为 true）
            super.setCanUseSkill(false);
        }

        @Override
        public boolean isNeedTarget() {
            return false;
        }

        public void init() {
            setCanUseSkill(false);
            Consumer<Object> silence = obj -> {
                if (!(obj instanceof List<?> list)) return;
                int turn = getInfo().getTotalTurns();
                if (silencedTurn == turn) return;// 本回合已经沉默过一个
                for (Object o : list) {
                    if (o instanceof FollowCard f && f.atArea()) {
                        silencedTurn = turn;
                        f.purify();
                        return;
                    }
                }
            };
            getEffects().add(new Effect(this, this, EffectTiming.WhenSummon, silence));
            getEffects().add(new Effect(this, this, EffectTiming.WhenEnemySummon, silence));
        }
    }
}
