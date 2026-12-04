package swarm;

import java.util.ArrayList;
import java.util.HashSet;

/** Herkesin alabileceği genel silahlar ve evrimleri (host'ta simüle edilir). */
final class Weapons {
    static final int METEOR_COLOR = 0xff8a1a;
    private static final ArrayList<Enemy> buf = new ArrayList<>();

    private Weapons() { }

    static void update(Game g, Player p, float dt) {
        blades(g, p, dt);
        chain(g, p, dt);
        aura(g, p, dt);
        hilal(g, p, dt);
        meteor(g, p, dt);
        lance(g, p, dt);
        thornsAuto(g, p, dt);
    }

    // ------------------------------------------------------------------ Dönen Kılıçlar / Kılıç Fırtınası
    static int bladeCount(Player p) {
        int bl = p.lvl("blades");
        return bl <= 0 ? 0 : (p.maxed("blades") ? 12 : 1 + bl);
    }

    static float bladeRadius(Game g, Player p) {
        float r = 3.0f;
        if (p.maxed("blades")) r += 1.0f + 1.2f * (float) Math.sin(g.time * 2.2f);
        return r * p.area;
    }

    private static void blades(Game g, Player p, float dt) {
        int n = bladeCount(p);
        if (n == 0) return;
        int bl = p.lvl("blades");
        float rad = bladeRadius(g, p);
        p.bladeAngle += dt * 3.2f;
        float dmg = (10 + 5 * bl) * (p.maxed("blades") ? 1.5f : 1f);
        for (int k = 0; k < n; k++) {
            double a = p.bladeAngle + k * Math.PI * 2 / n;
            float bx = p.x + (float) Math.cos(a) * rad, bz = p.z + (float) Math.sin(a) * rad;
            g.near(bx, bz, 4, buf);
            for (Enemy e : buf) {
                if (e.dead || e.bladeCd > 0) continue;
                float dx = e.x - bx, dz = e.z - bz, rr = 0.7f + e.radius;
                if (dx * dx + dz * dz < rr * rr) {
                    g.damage(p, e, dmg, true);
                    e.bladeCd = 0.45f;
                    g.knock(e, p.x, p.z, 4);
                }
            }
        }
    }

    // ------------------------------------------------------------------ Şimşek Zinciri / Fırtına Çekirdeği
    private static void chain(Game g, Player p, float dt) {
        int cl = p.lvl("chain");
        if (cl <= 0) return;
        boolean evo = p.maxed("chain");
        p.chainTimer -= dt * p.asMult;
        if (p.chainTimer > 0) return;
        p.chainTimer = evo ? 0.6f : Math.max(0.9f, 2.6f - 0.3f * cl);
        Enemy cur = g.nearest(p.x, p.z, 14);
        if (cur == null) return;
        HashSet<Enemy> hit = new HashSet<>();
        float px = p.x, pz = p.z, dmg = 22 + 9 * cl;
        int jumps = evo ? 8 : 2 + cl;
        for (int j = 0; j <= jumps && cur != null; j++) {
            g.lightning(px, pz, cur.x, cur.z);
            hit.add(cur);
            g.damage(p, cur, dmg, true);
            if (evo && !cur.dead) cur.rootT = Math.max(cur.rootT, 0.6f);
            g.burst(cur.x, 1, cur.z, 3, 0xbfe6ff, 3);
            px = cur.x;
            pz = cur.z;
            cur = g.nearestExcluding(px, pz, 7, hit);
        }
    }

    // ------------------------------------------------------------------ Buz Halkası / Mutlak Sıfır
    static float auraRadius(Player p) {
        return (2.6f + 0.4f * p.lvl("aura")) * p.area * (p.maxed("aura") ? 1.3f : 1f);
    }

    private static void aura(Game g, Player p, float dt) {
        int au = p.lvl("aura");
        if (au <= 0) return;
        float rad = auraRadius(p);
        p.auraTimer -= dt;
        if (p.auraTimer <= 0) {
            p.auraTimer = 0.3f;
            g.aoe(p, p.x, p.z, rad, 3 + 2 * au, e -> {
                e.slow = Math.max(e.slow, 0.3f);
                e.slowT = Math.max(e.slowT, 0.4f);
            }, false);
        }
        if (p.maxed("aura")) {
            p.freezeT -= dt;
            if (p.freezeT <= 0) {
                p.freezeT = 2.5f;
                g.aoe(p, p.x, p.z, rad, 60, e -> e.rootT = Math.max(e.rootT, 1.2f));
                g.ringFx(p.x, p.z, 0.5f, rad, 0.45f, 0x7fd8ff);
            }
        }
    }

    // ------------------------------------------------------------------ Hilal Bıçağı / Çifte Hilal
    private static void hilal(Game g, Player p, float dt) {
        int lv = p.lvl("hilal");
        if (lv <= 0) return;
        p.hilalT -= dt * p.asMult;
        if (p.hilalT > 0) return;
        p.hilalT = Math.max(0.9f, 1.8f - 0.12f * lv);
        boolean evo = p.maxed("hilal");
        Enemy t = g.nearest(p.x, p.z, 14);
        float base = t != null ? (float) Math.atan2(t.x - p.x, t.z - p.z) : p.face;
        int n = evo ? 4 : (lv >= 3 ? 2 : 1);
        float dmg = (18 + 6 * lv) * (evo ? 1.5f : 1f);
        for (int i = 0; i < n; i++) {
            float a = base + (float) (i * Math.PI * 2 / n);
            Projectile pr = g.shoot(p, ProjKind.BOOMERANG, p.x, p.z, (float) Math.sin(a), (float) Math.cos(a), 15, dmg, 9, evo ? 0.8f : 0.6f, 0xe8e0c0);
            pr.pierce = 9999;
            pr.y = 1.0f;
        }
    }

    // ------------------------------------------------------------------ Meteor / Kıyamet
    private static void meteor(Game g, Player p, float dt) {
        int lv = p.lvl("meteor");
        if (lv <= 0) return;
        p.meteorT -= dt;
        if (p.meteorT > 0) return;
        p.meteorT = Math.max(2f, 4.2f - 0.3f * lv);
        boolean evo = p.maxed("meteor");
        int n = evo ? 5 : (lv >= 3 ? 2 : 1);
        g.near(p.x, p.z, 18, buf);
        buf.removeIf(e -> e.dead || Math.hypot(e.x - p.x, e.z - p.z) > 18);
        if (buf.isEmpty()) return;
        final float dmg = 45 + 15 * lv, rad = 2.6f * p.area;
        for (int i = 0; i < n; i++) {
            Enemy e = buf.get(g.rng.nextInt(buf.size()));
            final float tx = e.x + (g.rng.nextFloat() - .5f) * 2, tz = e.z + (g.rng.nextFloat() - .5f) * 2;
            g.telegraph(tx, tz, rad, 0.8f + i * 0.12f, METEOR_COLOR, () -> {
                g.aoe(p, tx, tz, rad, dmg, null);
                g.explosion(tx, tz, rad, METEOR_COLOR);
                if (evo) {
                    Zone zn = new Zone();
                    zn.x = tx;
                    zn.z = tz;
                    zn.radius = rad;
                    zn.life = zn.max = 2.5f;
                    zn.color = 0xff6a1a;
                    zn.owner = p;
                    zn.dps = 10 + 4 * lv;
                    g.zones.add(zn);
                }
            });
        }
    }

    // ------------------------------------------------------------------ Ruh Mızrağı / Yıldız Kırıcı
    private static void lance(Game g, Player p, float dt) {
        int lv = p.lvl("mizrak");
        if (lv <= 0) return;
        p.lanceT -= dt * p.asMult;
        if (p.lanceT > 0) return;
        Enemy best = null;
        for (Enemy e : g.enemies) {
            if (e.dead) continue;
            float dx = e.x - p.x, dz = e.z - p.z;
            if (dx * dx + dz * dz > 18 * 18) continue;
            if (best == null || e.hp > best.hp) best = e;
        }
        if (best == null) { p.lanceT = 0.3f; return; }
        p.lanceT = Math.max(1.0f, 2.4f - 0.15f * lv);
        boolean evo = p.maxed("mizrak");
        Projectile pr = g.shoot(p, ProjKind.LANCE, p.x, p.z, best.x - p.x, best.z - p.z, 34, (80 + 30 * lv) * (evo ? 1.6f : 1f), 22, 0.6f, 0x7ff9e0);
        pr.y = 1.3f;
        pr.knock = 3;
        if (evo) pr.pierce = 9999;
    }

    // ------------------------------------------------------------------ Diken Zırhı / Demir Bakire
    /** Temas eden düşmana geri dönen hasar (Zırh MAX + Diken Zırhı). */
    static float contactThorns(Player p) {
        int lv = p.lvl("diken");
        return p.thorns + (lv > 0 ? 15 + 10 * lv : 0);
    }

    /** Oyuncu hasar alınca çağrılır. */
    static void onHurt(Game g, Player p) {
        int lv = p.lvl("diken");
        if (lv <= 0 || p.thornPulseT > 0) return;
        p.thornPulseT = 1f;
        thornPulse(g, p, 3f * p.area, 20 + 8 * lv);
    }

    private static void thornsAuto(Game g, Player p, float dt) {
        if (p.thornPulseT > 0) p.thornPulseT -= dt;
        if (!p.maxed("diken")) return;
        if (p.thornPulseT <= 0) {
            p.thornPulseT = 2f;
            thornPulse(g, p, 4.5f * p.area, 2 * (20 + 8 * p.lvl("diken")));
        }
    }

    private static void thornPulse(Game g, Player p, float rad, float dmg) {
        g.aoe(p, p.x, p.z, rad, dmg, e -> g.knock(e, p.x, p.z, 6));
        g.ringFx(p.x, p.z, 0.4f, rad, 0.3f, 0xc8a070);
    }
}
