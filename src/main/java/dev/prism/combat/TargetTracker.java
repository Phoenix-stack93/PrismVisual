package dev.prism.combat;

import net.minecraft.world.entity.LivingEntity;

import java.util.ArrayList;
import java.util.List;

/** Запоминает сущностей, по которым игрок недавно ударил (только на стороне клиента, ничего не отправляет). */
public final class TargetTracker {
    public static final class Tracked {
        public final LivingEntity entity;
        public long time;

        Tracked(LivingEntity e, long t) {
            entity = e;
            time = t;
        }
    }

    private static final List<Tracked> LIST = new ArrayList<>();
    private static LivingEntity target;
    private static long hitTime;

    private TargetTracker() {
    }

    public static void hit(LivingEntity e) {
        long now = System.currentTimeMillis();
        target = e;
        hitTime = now;
        for (int i = 0; i < LIST.size(); i++) {
            if (LIST.get(i).entity == e) {
                LIST.get(i).time = now;
                return;
            }
        }
        if (LIST.size() >= 8) LIST.remove(0);
        LIST.add(new Tracked(e, now));
    }

    public static LivingEntity target() {
        return target;
    }

    public static long hitTime() {
        return hitTime;
    }

    public static void clearTarget() {
        target = null;
    }

    public static List<Tracked> list() {
        return LIST;
    }

    public static void clear() {
        if (target != null || !LIST.isEmpty()) {
            target = null;
            LIST.clear();
        }
    }
}
