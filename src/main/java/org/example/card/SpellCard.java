package org.example.card;

import org.example.constant.CardType;
import org.example.game.PlayerInfo;

import java.util.ArrayList;

public abstract class SpellCard extends Card{

    /** 法术的可选目标里去掉有【扰魔】的随从 */
    @Override
    public org.example.game.Play getPlay() {
        org.example.game.Play p = super.getPlay();
        if (p == null || p.targetNum() <= 0) return p;
        return new org.example.game.Play(() -> p.canTargets().get().stream()
                .map(l -> l.stream().filter(o -> !(o instanceof FollowCard f && f.hasKeyword("扰魔")))
                        .collect(java.util.stream.Collectors.toCollection(java.util.ArrayList::new)))
                .collect(java.util.stream.Collectors.toCollection(java.util.ArrayList::new)),
                p.targetNum(), p.mustTarget(), p.choiceNum(), p.effect());
    }
    public final CardType TYPE = CardType.SPELL;

    @Override
    public String getType() {
        return TYPE.getName();
    }

    // 法术自动施放
    public void autoPlay(){
        PlayerInfo player = ownerPlayer();

        if(!player.getHandPlayable().test(this)){
            info.msgToThisPlayer("由于限制，目前无法自动施放！");
            return;
        }
        info.msg(getNameWithOwner() + "触发自动施放！");
        player.count(org.example.constant.CounterKey.SPELL_COST_ALL, getCost());
        player.getGraveyard().add(this);
        player.countToGraveyard(1);
        player.getHand().remove(this);

        int temp = player.getDiscoverMax();
        player.setDiscoverMax(1);// 发现效果取随机1张
        getPlay().effect().accept(0,new ArrayList<>());
        player.setDiscoverMax(temp);
    }
}
