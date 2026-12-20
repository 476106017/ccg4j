package org.example.game;

import lombok.Getter;
import lombok.Setter;
import org.example.card.Card;
import org.example.system.Database;

import java.lang.reflect.InvocationTargetException;
import java.util.*;

@Getter
@Setter
public class PlayerDeck {

    Class<? extends Leader> leaderClass;
    String deckName = "我的卡组";
    List<String> activeDeck = new ArrayList<>();
    List<String> availableDeck = new ArrayList<>();

    public Leader getLeader(int owner, GameInfo info) {
        try {
            Leader leader = leaderClass.getDeclaredConstructor().newInstance();
            leader.setOwner(owner);
            leader.setInfo(info);
            return leader;
        } catch (NoSuchMethodException | InstantiationException | IllegalAccessException
                | InvocationTargetException e) {
            throw new RuntimeException(e);
        }
    }

    public List<Card> getActiveDeckInstance(int owner, GameInfo info) {
        List<Card> _return = new ArrayList<>();
        activeDeck.forEach(code -> {
            try {
                Card prototype = Database.getPrototypeByName(code);
                if (prototype != null) {
                    Card card = prototype.createInstance();
                    card.setOwner(owner);
                    card.setInfo(info);
                    card.init();
                    _return.add(card);
                }
            } catch (Exception e) {
                throw new RuntimeException(e);
            }
        });
        return _return;
    }

    public Map<String, Object> describe() {
        Map<String, Object> _return = new HashMap<>();
        if (leaderClass != null) {
            _return.put("leader", leaderClass.getSimpleName());
        }

        List<Map<String, Object>> deck = activeDeck.stream()
                .map(Database::getPrototypeByName)
                .filter(Objects::nonNull)
                .sorted(Comparator.comparing(Card::getCost))
                .map(card -> {
                    Map<String, Object> m = new HashMap<>();
                    m.put("name", card.getName());
                    m.put("cost", card.getCost());
                    m.put("atk", card.getAtkAsInteger());
                    m.put("hp", card.getHpAsInteger());

                    String mark = "";
                    try {
                        mark = card.getMark();
                    } catch (Exception e) {
                        mark = "加载描述失败";
                    }
                    m.put("mark", mark);

                    String subMark = "";
                    try {
                        subMark = card.getSubMark();
                    } catch (Exception e) {
                        subMark = "";
                    }
                    m.put("subMark", subMark);

                    m.put("type", card.getType());
                    m.put("rarity", card.getRarity() != null ? card.getRarity().name() : "BRONZE");
                    m.put("keywords", card.getKeywords());
                    m.put("race", card.getRace());
                    return m;
                }).toList();
        _return.put("deck", deck);
        _return.put("deckName", deckName != null ? deckName : "我的卡组");
        return _return;
    }
}
