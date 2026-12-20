package org.example.system;

import com.google.gson.*;
import com.google.gson.reflect.TypeToken;
import jakarta.websocket.Encoder;
import org.example.system.util.Func;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.Map;
import java.util.Set;
import java.util.TreeMap;

@Configuration
public class GsonConfig {


    @Bean
    public Gson gson(){
        return new GsonBuilder()
        .setDateFormat("yyyy-MM-dd HH:mm:ss")
        .setExclusionStrategies(new CardStateExclusion())
        .registerTypeAdapter(
            new TypeToken<TreeMap<String, Object>>() {}.getType(),
            (JsonDeserializer<TreeMap<String, Object>>) (json, typeOft, context) -> {

                TreeMap<String, Object> treeMap = new TreeMap<>();
                JsonObject jsonObject = json.getAsJsonObject();
                Set<Map.Entry<String, JsonElement>> entrySet = jsonObject.entrySet();
                for (Map.Entry<String, JsonElement> entry : entrySet) {
                    treeMap.put(entry.getKey(), entry.getValue());
                }
                return treeMap;
            })
        .create();
    }
    /**
     * 具体卡牌类里保存的“对局对象引用”（目标随从、效果、卡牌列表等）不下发给前端。
     * <p>
     * 这些字段会形成循环引用（卡牌 → 目标随从 → 效果 → 卡牌 ...），Gson 序列化时 StackOverflowError。
     * 实测：暗影萨满的【枷锁】（灵魂绑定，会回到手牌）持有 target/effect 字段，
     * 打出后推送棋盘直接栈溢出，WebSocket 被 Tomcat 关闭，玩家被判断线负。
     * 前端只用到卡牌的基础字段（名字、费用、描述、攻防等，都定义在基类里），所以按“声明在具体卡牌类里、
     * 且类型是对局对象/效果或其集合”的规则排除即可。
     */
    static class CardStateExclusion implements ExclusionStrategy {
        private static final Set<Class<?>> BASE = Set.of(
            org.example.game.GameObj.class, org.example.card.Card.class, org.example.card.AreaCard.class,
            org.example.card.FollowCard.class, org.example.card.AmuletCard.class, org.example.card.SpellCard.class,
            org.example.card.EquipmentCard.class, org.example.game.Leader.class);

        @Override
        public boolean shouldSkipField(FieldAttributes f) {
            Class<?> owner = f.getDeclaringClass();
            if (!org.example.game.GameObj.class.isAssignableFrom(owner) || BASE.contains(owner)) return false;
            return isGameRef(f.getDeclaredClass()) || containsGameRef(f.getDeclaredType());
        }

        private static boolean isGameRef(Class<?> c) {
            return org.example.game.GameObj.class.isAssignableFrom(c)
                || org.example.game.Effect.class.isAssignableFrom(c)
                || org.example.game.Damage.class.isAssignableFrom(c)
                || org.example.game.GameInfo.class.isAssignableFrom(c)
                || org.example.game.PlayerInfo.class.isAssignableFrom(c);
        }

        private static boolean containsGameRef(java.lang.reflect.Type t) {
            if (t instanceof java.lang.reflect.ParameterizedType pt) {
                for (java.lang.reflect.Type a : pt.getActualTypeArguments()) {
                    if (a instanceof Class<?> c && isGameRef(c)) return true;
                    if (containsGameRef(a)) return true;
                }
            }
            if (t instanceof java.lang.reflect.WildcardType wt) {
                for (java.lang.reflect.Type u : wt.getUpperBounds()) if (u instanceof Class<?> c && isGameRef(c)) return true;
            }
            return false;
        }

        @Override
        public boolean shouldSkipClass(Class<?> clazz) { return false; }
    }

    @lombok.extern.slf4j.Slf4j
    public static class MyEncoder implements Encoder.Text<Object> {

        @Override
        public String encode(Object object) {
            try {
                return Func.toJson(object);
            }catch (Exception e){
                // 记下是哪种对象序列化失败（取自 optimize-refactor-game 分支）
                log.error("WebSocket 消息序列化失败，对象类型：{}", object != null ? object.getClass().getName() : "null", e);
            }
            return "";
        }
    }


}
