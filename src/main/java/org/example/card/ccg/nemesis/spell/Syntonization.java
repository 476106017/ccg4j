package org.example.card.ccg.nemesis.spell;

import org.example.card.CardInfo;
import org.example.card.HiddenCard;
import lombok.Getter;
import lombok.Setter;
import org.example.card.Card;
import org.example.card.SpellCard;
import org.example.card.ccg.nemesis.Yuwan;
import org.example.game.Play;
import org.example.system.Database;
import org.example.system.util.Lists;

import java.util.ArrayList;
import java.util.List;
import org.example.constant.CardRarity;

@HiddenCard("只发现创造物")
@Getter
@Setter
@CardInfo(
    name = "创造物的同步",
    job = "复仇者",
    race = {""},
    rarity = CardRarity.BRONZE,
    cost = 1,
    mark = """
        ‧解析的创造物
        ‧增殖的创造物
        ‧绚烂的创造物
        ‧典范转移
        发现其中一张牌。
        """
)
public class Syntonization extends SpellCard {

    public void init() {

        setPlay(new Play(
            ()-> ownerPlayer().discoverCard(
                List.of(Database.getPrototype(Yuwan.AnalyzingArtifact.class),
                    Database.getPrototype(Yuwan.BifurcatingArtifact.class),
                    Database.getPrototype(Yuwan.RadiantArtifact.class),
                    Database.getPrototype(Yuwan.ParadigmShift.class)),
            prototype -> ownerPlayer().addHand(prototype.copyBy(ownerPlayer())))));
    }

}
