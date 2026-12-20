package org.example.card.anime.jojo.follow;

import lombok.Getter;
import lombok.Setter;
import org.example.card.CardInfo;
import org.example.card.AreaCard;
import org.example.card.FollowCard;
import org.example.game.Play;
import org.example.system.util.Lists;

import java.util.List;
import org.example.constant.CardRarity;

@Getter
@Setter
@CardInfo(
    name = "空条承太郎",
    job = "jojo",
    race = {"替身使者", "乔斯达家族"},
    rarity = CardRarity.GOLD,
    cost = 7,
    atk = 5,
    hp = 17,
    mark = """
        战吼：攻击敌方最前排随从（若敌方无随从则攻击主战者），重复3次
        """
)
public class KujoJotaro extends FollowCard {

    public void init() {
        setMaxHp(getHp());
        setPlay(new Play(() ->{
            info.msg("欧拉欧拉欧拉！");
            for (int i = 0; i < 3; i++) {
                if(!atArea())return;

                List<AreaCard> areaFollows = enemyPlayer().getAreaFollows();
                if(areaFollows.isEmpty())
                    attack(enemyLeader());
                else
                    attack(areaFollows.get(0));
            }
        }));
    }

}
