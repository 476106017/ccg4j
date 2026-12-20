package org.example.card.ccg.necromancer.spell;

import lombok.Getter;
import lombok.Setter;
import org.example.card.CardInfo;
import org.example.card.FollowCard;
import org.example.card.SpellCard;
import org.example.card._derivant.Derivant;
import org.example.game.Play;
import org.example.system.util.Lists;

import java.util.List;
import org.example.constant.CardRarity;

@Getter
@Setter
@CardInfo(
    name = "统率灵魂",
    job = "死灵术士",
    rarity = CardRarity.BRONZE,
    cost = 2,
    mark = """
        破坏1个自己的随从
        召唤2个怨灵
        抽2张牌
        """
)
public class CorralSouls extends SpellCard {

    public void init() {
        setPlay(new Play(()->ownerPlayer().getAreaFollowsAsGameObj(),
            true,
            obj->{
                destroy((FollowCard)obj);
                ownerPlayer().summon(List.of(createCard(Derivant.Ghost.class),createCard(Derivant.Ghost.class)));
                ownerPlayer().draw(2);
            }));
    }

}
