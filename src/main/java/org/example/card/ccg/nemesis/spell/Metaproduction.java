package org.example.card.ccg.nemesis.spell;

import org.example.card.CardInfo;
import org.example.card.HiddenCard;
import lombok.Getter;
import lombok.Setter;
import org.example.card.Card;
import org.example.card.SpellCard;
import org.example.card.ccg.nemesis.Yuwan;
import org.example.constant.EffectTiming;
import org.example.game.Effect;
import org.example.game.Play;
import org.example.system.util.Lists;

import java.util.ArrayList;
import java.util.List;
import org.example.constant.CardRarity;

@HiddenCard("只生成创造物")
@Getter
@Setter
@CardInfo(
    name = "创造术",
    job = "复仇者",
    race = {""},
    rarity = CardRarity.BRONZE,
    cost = 1,
    mark = """
        增加1张解析的创造物卡片到牌堆中。
        自己的回合结束时，抽取1张卡片。
        """
)
public class Metaproduction extends SpellCard {

    public void init() {

        setPlay(new Play(
            ()->{
                ownerPlayer().addDeck(createCard(Yuwan.AnalyzingArtifact.class));
                ownerLeader().addEffect(
                    new Effect(this,null, EffectTiming.EndTurn, 1,
                        obj -> ownerPlayer().draw(1)
                    ), false);
            }));
    }

}
