package org.example.card.ccg.warlock.spell;

import org.example.card.CardInfo;
import org.example.card.HiddenCard;
import lombok.Getter;
import lombok.Setter;
import org.example.card.SpellCard;
import org.example.game.Play;
import org.example.game.PlayerInfo;
import org.example.system.util.Lists;

import java.util.List;
import org.example.constant.CardRarity;

@HiddenCard("摧毁自己的牌库")
@Getter
@Setter
@CardInfo(
    name = "终极手段",
    job = "术士",
    race = {"邪能"},
    rarity = CardRarity.BRONZE,
    cost = 6,
    mark = """
        摧毁我方牌库
        超抽效果改为：回复与疲劳伤害等量的生命值
        抽1张牌
        """
)
public class LastResort extends SpellCard {

    public void init() {
        setPlay(new Play(()->{
            PlayerInfo player = ownerPlayer();

            info.exile(player.getDeckCopy());

            ownerLeader().setOverDraw(integer -> {
                for (int i = 0; i < integer; i++) {
                    player.heal(player.countWeary());
                }
            });

            player.draw(1);
        }));
    }

}
