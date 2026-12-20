package org.example.card;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/** 判断一张卡是否为隐藏卡（见 {@link HiddenCard}） */
public final class HiddenCards {
    private static final Map<Class<?>, Boolean> CACHE = new ConcurrentHashMap<>();
    private static final Map<String, Boolean> PACKAGE_CACHE = new ConcurrentHashMap<>();
    private static final String ROOT = "org.example.card";

    private HiddenCards() {}

    public static boolean isHidden(Class<?> cls) {
        return CACHE.computeIfAbsent(cls, HiddenCards::compute);
    }

    private static boolean compute(Class<?> cls) {
        // 衍生物（内部类）跟随外部卡
        for (Class<?> c = cls; c != null; c = c.getEnclosingClass()) {
            if (c.isAnnotationPresent(HiddenCard.class)) return true;
        }
        // 包及其上级包（直到 org.example.card）上的 package-info 注解
        String pkg = cls.getPackageName();
        while (pkg.startsWith(ROOT) && pkg.length() > ROOT.length()) {
            if (packageHidden(pkg, cls.getClassLoader())) return true;
            pkg = pkg.substring(0, pkg.lastIndexOf('.'));
        }
        return false;
    }

    private static boolean packageHidden(String pkg, ClassLoader loader) {
        return PACKAGE_CACHE.computeIfAbsent(pkg, p -> {
            try {
                Class<?> info = Class.forName(p + ".package-info", false, loader);
                return info.isAnnotationPresent(HiddenCard.class);
            } catch (ClassNotFoundException e) {
                return false;
            }
        });
    }
}
