package org.example.card.anime.jojo.follow;

import lombok.Getter;
import lombok.Setter;
import org.example.card.CardInfo;
import org.example.card.FollowCard;
import org.example.game.Play;
import org.example.system.util.Lists;

import java.util.List;
import org.example.constant.CardRarity;

@Getter
@Setter
@CardInfo(
    name = "空条徐伦",
    job = "jojo",
    race = {"替身使者", "乔斯达家族"},
    rarity = CardRarity.SILVER,
    cost = 4,
    atk = 3,
    hp = 3,
    mark = """
        1回合可以攻击2次
        """
)
public class JolyneCujoh extends FollowCard {

    public void init() {
        setMaxHp(getHp());
        getKeywords().add("突进");
        getKeywords().add("远程");
        setTurnAttackMax(2);
        setPlay(new Play(() ->
            info.msg("空条徐伦：我必会在这片「石之海」当中重获自由！")
        ));
    }

}
