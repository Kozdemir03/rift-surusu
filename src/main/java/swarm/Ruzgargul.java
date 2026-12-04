package swarm;

import org.joml.Matrix4f;

import java.nio.ByteBuffer;
import java.util.ArrayList;
import java.util.List;

/**
 * Çift yelpazeli dansçı (suikastçı arketipi). Bekleme süresi yerine ENERJİ yükleriyle çalışır.
 * Yelpaze (Q) kızıl mühür, adım (E) kara mühür bırakır; ikisini birden taşıyan düşman sabitlenir ve patlar.
 * R ve F, iki enerji harcayan kombolardır.
 */
final class Ruzgargul extends Champion {
    static final int RED = 0xc8243a, DARK = 0x1e1420, GOLD = 0xe8c25a, SKIN = 0xf2d3c0, HAIR = 0x15101a, PINK = 0xffb0c8;

    float energy = 4, maxEnergy = 4, regenTime = 2.2f;
    float fanAngle = 100, secondMult = 2f, qDmg = 45, dashRange = 6, dashDmg = 35, markDmg = 80, markRadius = 2.5f, fanDmg = 16;
    float spinT, spinTick, danceT, danceTick, castAnim, dashWindow, refundT, spinAngle;
    int dashLeft, energyLv;
    private final ArrayList<Enemy> hits = new ArrayList<>();
    private final ArrayList<Enemy> bursts = new ArrayList<>();
    private final Matrix4f b2 = new Matrix4f(), hand = new Matrix4f();

    Ruzgargul() {
        super("Rüzgârgül", "Çift Yelpazeli Dansçı",
                "Hızlı ve kırılgan bir suikastçı. Enerjiyle çalışır: yelpazeyle kızıl, adımla kara mühür bırak; iki mühür birleşince düşman donar ve patlar.",
                0xff4a6a);
        abil[0] = "Yelpaze Savuruşu";
        abilDesc[0] = "1 enerji. Önüne geniş yelpaze darbesi (kızıl mühür), ardından aynı yere 2 kat hasarlı ikinci darbe.";
        abil[1] = "Rüzgâr Adımı";
        abilDesc[1] = "1 enerji. Fare yönüne atılır, yoldakilere hasar verir (kara mühür). 1.5 sn içinde ikinci adım bedava.";
        abil[2] = "Kızıl Kasırga";
        abilDesc[2] = "Kombo, 2 enerji. İleri atılıp 1.2 sn kendi etrafında döner; çevreye sürekli hasar ve iki mühür.";
        abil[3] = "Yaprak Dansı";
        abilDesc[3] = "Kombo, 2 enerji. 1.3 sn dokunulmaz olur ve etrafa yaprak patlamaları savurur.";
        passive = "Çift Mühür: kızıl + kara mühürlü düşman 1.2 sn sabitlenir ve patlar. 4 enerji yükü; Odak dolumu hızlandırır.";
        for (int i = 0; i < 4; i++) cdMax[i] = regenTime;
        baseHp = 105;
        baseSpeed = 7.8f;
    }

    private int comboCost() { return me != null && me.maxed("r_energy") ? 1 : 2; }

    private float cost(int slot) {
        return switch (slot) {
            case 0 -> 1;
            case 1 -> dashWindow > 0 && dashLeft > 0 ? 0 : 1;
            default -> comboCost();
        };
    }

    @Override
    void tryCast(Game g, int slot) {
        float c = cost(slot);
        if (energy < c) return;
        if (cast(g, slot)) {
            energy -= c;
            if (c >= 1) castBonus();
        }
    }

    @Override
    void tick(Game g, float dt) {
        Player p = me;
        float rt = regenTime * p.cdMult;
        energy = Math.min(maxEnergy, energy + dt / rt);
        if (dashWindow > 0) dashWindow -= dt;
        else dashLeft = 0;
        if (refundT > 0) refundT -= dt;
        if (castAnim > 0) castAnim -= dt;
        for (int i = 0; i < 4; i++) { // HUD: bir sonraki kullanım için kalan süre
            float c = cost(i);
            cdMax[i] = Math.max(0.01f, c * regenTime);
            cd[i] = energy >= c ? 0 : (c - energy) * rt;
        }

        if (spinT > 0) {
            spinT -= dt;
            spinAngle += dt * 22;
            spinTick -= dt;
            if (spinTick <= 0) {
                spinTick = 0.2f;
                float rad = 4f * p.area;
                g.aoe(me, p.x, p.z, rad, 22, e -> {
                    mark(e, true);
                    mark(e, false);
                    g.knock(e, p.x, p.z, 2);
                });
                flushBursts(g);
                for (int i = 0; i < 4; i++) {
                    double a = g.rng.nextDouble() * Math.PI * 2;
                    g.spark(p.x + (float) Math.cos(a) * rad * 0.8f, 1f, p.z + (float) Math.sin(a) * rad * 0.8f, i % 2 == 0 ? RED : GOLD);
                }
            }
        } else spinAngle = 0;
        if (danceT > 0) {
            danceT -= dt;
            danceTick -= dt;
            if (danceTick <= 0) {
                danceTick = 0.3f;
                float rad = 4.5f * p.area;
                g.aoe(me, p.x, p.z, rad, 40, e -> g.knock(e, p.x, p.z, 5));
                g.ringFx(p.x, p.z, 0.5f, rad, 0.3f, PINK);
                for (int i = 0; i < 6; i++) g.spark(p.x + g.rng.nextFloat() * 3 - 1.5f, 0.6f + g.rng.nextFloat() * 1.5f, p.z + g.rng.nextFloat() * 3 - 1.5f, PINK);
            }
        }
        if (spinT > 0) return; // dönerken temel saldırı yok

        atkTimer -= dt * p.asMult;
        if (atkTimer <= 0) {
            if (g.aim(me, 9.5f)) {
                float dx = p.aimX - p.x, dz = p.aimZ - p.z;
                for (int i = 0; i < 1 + p.projBonus; i++) {
                    float[] d = dir(dx, dz, spreadOffset(i, 0.18f));
                    Projectile pr = g.shoot(me, ProjKind.FAN, p.x, p.z, d[0], d[1], 18, fanDmg, 9, 0.45f, RED);
                    pr.pierce += 1;
                    pr.y = 1.1f;
                }
                castAnim = Math.max(castAnim, 0.15f);
                atkTimer = 1f / 1.3f;
            } else atkTimer = 0;
        }
    }

    // ------------------------------------------------------------------ mühürler
    /** Kızıl (a=true) ya da kara mühür bırakır; ikisi birleşirse patlama sıraya girer. */
    private void mark(Enemy e, boolean crimson) {
        if (e.dead) return;
        if (crimson) e.markA = 5f;
        else e.markB = 5f;
        if (e.markA > 0 && e.markB > 0 && !bursts.contains(e)) bursts.add(e);
    }

    /** Patlamalar aoe döngüsünün dışında işlenir (iç içe aoe olmasın). */
    private void flushBursts(Game g) {
        if (bursts.isEmpty()) return;
        boolean evo = me.maxed("r_mark");
        for (Enemy e : new ArrayList<>(bursts)) {
            e.markA = 0;
            e.markB = 0;
            float rad = markRadius * me.area * (evo ? 1.5f : 1f), dmg = markDmg * (evo ? 1.5f : 1f);
            float x = e.x, z = e.z;
            if (!e.dead) e.rootT = Math.max(e.rootT, 1.2f);
            g.aoe(me, x, z, rad, dmg, o -> {
                if (evo) { o.slow = Math.max(o.slow, 0.5f); o.slowT = Math.max(o.slowT, 2f); }
            });
            g.explosion(x, z, rad, RED);
            g.ringFx(x, z, 0.3f, rad, 0.3f, 0x4a2a6a);
        }
        bursts.clear();
    }

    // ------------------------------------------------------------------ yetenekler
    private void cone(Game g, float ang, float mult) {
        if (me.downed) return;
        float rad = 5f * me.area;
        boolean full = me.maxed("r_fan");
        float half = full ? (float) Math.PI : (float) Math.toRadians(fanAngle / 2);
        g.near(me.x, me.z, rad + 3, hits);
        for (Enemy e : new ArrayList<>(hits)) {
            if (e.dead) continue;
            float dx = e.x - me.x, dz = e.z - me.z, d = (float) Math.sqrt(dx * dx + dz * dz);
            if (d > rad + e.radius) continue;
            float a = (float) Math.atan2(dx, dz) - ang;
            while (a > Math.PI) a -= (float) (2 * Math.PI);
            while (a < -Math.PI) a += (float) (2 * Math.PI);
            if (Math.abs(a) > half && d > e.radius + 0.6f) continue;
            g.damage(me, e, qDmg * mult, true);
            mark(e, true);
            g.knock(e, me.x, me.z, 3);
        }
        flushBursts(g);
        int steps = full ? 20 : 12;
        for (int i = 0; i <= steps; i++) {
            float a = ang - half + 2 * half * i / steps;
            g.spark(me.x + (float) Math.sin(a) * rad * 0.85f, 1.0f, me.z + (float) Math.cos(a) * rad * 0.85f, mult > 1 ? GOLD : RED);
        }
    }

    /** Fare yönüne atılır; yol boyunca hasar + kara mühür (gerekirse ikisi). */
    private void dash(Game g, float dist, boolean bothMarks) {
        Player p = me;
        float dx = p.mouseX - p.x, dz = p.mouseZ - p.z, len = (float) Math.hypot(dx, dz);
        float nx, nz;
        if (len < 0.1f) { nx = (float) Math.sin(p.face); nz = (float) Math.cos(p.face); }
        else { nx = dx / len; nz = dz / len; }
        float ex = Game.clampA(p.x + nx * dist), ez = Game.clampA(p.z + nz * dist);
        float sx = ex - p.x, sz = ez - p.z, l2 = Math.max(1e-4f, sx * sx + sz * sz);
        g.near((p.x + ex) / 2, (p.z + ez) / 2, dist / 2 + 3, hits);
        for (Enemy e : new ArrayList<>(hits)) {
            if (e.dead) continue;
            float t = Math.max(0, Math.min(1, ((e.x - p.x) * sx + (e.z - p.z) * sz) / l2));
            float qx = e.x - (p.x + sx * t), qz = e.z - (p.z + sz * t), rr = 1.3f + e.radius;
            if (qx * qx + qz * qz > rr * rr) continue;
            g.damage(me, e, dashDmg, true);
            mark(e, false);
            if (bothMarks) mark(e, true);
        }
        flushBursts(g);
        for (int i = 0; i < 10; i++) {
            float t = i / 9f;
            g.spark(p.x + sx * t, 0.8f, p.z + sz * t, i % 2 == 0 ? PINK : RED);
        }
        p.face = (float) Math.atan2(nx, nz);
        p.faceLock = 0.4f;
        p.dashT = 0.16f;
        p.dashVx = sx / 0.16f;
        p.dashVz = sz / 0.16f;
        p.invulnT = Math.max(p.invulnT, 0.2f);
        refundT = 0.5f;
    }

    @Override
    boolean cast(Game g, int slot) {
        Player p = me;
        switch (slot) {
            case 0 -> {
                final float ang = (float) Math.atan2(p.mouseX - p.x, p.mouseZ - p.z);
                p.face = ang;
                p.faceLock = 0.6f;
                cone(g, ang, 1f);
                g.later(0.45f, () -> cone(g, ang, secondMult));
                castAnim = 0.35f;
                return true;
            }
            case 1 -> {
                boolean free = dashWindow > 0 && dashLeft > 0;
                dash(g, dashRange, false);
                if (free) dashLeft--;
                else {
                    dashLeft = me.maxed("r_dash") ? 2 : 1;
                    dashWindow = 1.5f;
                }
                return true;
            }
            case 2 -> {
                dash(g, 4, true);
                spinT = 1.2f;
                spinTick = 0.16f;
                g.shake(0.15f);
                return true;
            }
            case 3 -> {
                p.invulnT = Math.max(p.invulnT, 1.3f);
                danceT = 1.3f;
                danceTick = 0;
                g.ringFx(p.x, p.z, 0.3f, 3f, 0.4f, PINK);
                return true;
            }
        }
        return false;
    }

    @Override
    void onKill(Game g, Enemy e) {
        if (refundT > 0 && me.maxed("r_dash")) energy = Math.min(maxEnergy, energy + 0.5f);
    }

    @Override
    String status() {
        int full = (int) Math.floor(energy + 1e-3);
        String s = "Enerji " + "•".repeat(Math.max(0, full)) + "·".repeat(Math.max(0, (int) maxEnergy - full));
        if (dashWindow > 0 && dashLeft > 0) s += "   Adım hazır!";
        if (danceT > 0) s += "   DOKUNULMAZ";
        return s;
    }

    @Override
    int shieldColor() { return PINK; }

    @Override
    List<Upgrade> special() {
        return List.of(
                new Upgrade("r_fan", "Geniş Yelpaze", "Yelpaze açısı +20°, ikinci darbe çarpanı +0.3.", 5, 0xffc8243a, g -> { fanAngle += 20; secondMult += 0.3f; })
                        .evo("Tam Çember", "Yelpaze darbesi 360° tam daireye dönüşür."),
                new Upgrade("r_dash", "Uzun Adım", "Atılma mesafesi +1, adım hasarı +%20.", 5, 0xffffb0c8, g -> { dashRange += 1; dashDmg *= 1.2f; })
                        .evo("Üçlü Adım", "Atılma zinciri 3 adıma çıkar; adım sırasında öldürünce yarım enerji geri gelir."),
                new Upgrade("r_energy", "Enerji Akışı", "Enerji dolumu %10 hızlanır; her iki seviyede +1 maks. enerji.", 5, 0xffe8c25a, g -> {
                    regenTime *= 0.9f;
                    if (++energyLv % 2 == 1) maxEnergy += 1;
                }).evo("Kombo Ustası", "Kombolar (R ve F) 2 yerine 1 enerji harcar."),
                new Upgrade("r_mark", "Mühür Patlaması", "Çift mühür patlamasının alanı +%20, hasarı +%30.", 5, 0xff6a2a8a, g -> { markRadius *= 1.2f; markDmg *= 1.3f; })
                        .evo("Kızıl Kıyamet", "Mühür patlaması 1.5 kat büyük ve güçlü olur, vurduklarını 2 sn yavaşlatır.")
        );
    }

    // ------------------------------------------------------------------ ağ görsel durumu
    @Override
    void visualTick(float dt) {
        super.visualTick(dt);
        if (spinT > 0) { spinT -= dt; spinAngle += dt * 22; } else spinAngle = 0;
        if (danceT > 0) danceT -= dt;
        if (castAnim > 0) castAnim -= dt;
    }

    @Override
    void writeVis(ByteBuffer b) {
        b.put(q(energy, 20));
        b.put((byte) maxEnergy);
        b.put(q(spinT, 20));
        b.put(q(danceT, 20));
        b.put(q(castAnim, 100));
        b.put((byte) (dashWindow > 0 && dashLeft > 0 ? 1 : 0));
    }

    @Override
    void readVis(ByteBuffer b) {
        energy = u8(b) / 20f;
        maxEnergy = u8(b);
        spinT = u8(b) / 20f;
        danceT = u8(b) / 20f;
        castAnim = u8(b) / 100f;
        boolean ready = b.get() != 0;
        dashWindow = ready ? 1 : 0;
        dashLeft = ready ? 1 : 0;
    }

    // ------------------------------------------------------------------ model
    @Override
    void render(Renderer r, Matrix4f base, float t, boolean moving) {
        Matrix4f b = b2.set(base).rotateY(spinAngle);
        float run = moving ? 13 : 0;
        float swing = moving ? (float) Math.sin(t * run) * 0.6f : 0;
        float bob = moving ? Math.abs((float) Math.sin(t * run)) * 0.06f : (float) Math.sin(t * 2.5f) * 0.02f;
        boolean act = castAnim > 0 || spinT > 0;

        for (int s = -1; s <= 1; s += 2) {
            r.draw(r.cyl, r.m(b).translate(0.11f * s, 0.7f, 0).rotateX(swing * s).translate(0, -0.35f, 0).scale(0.1f, 0.7f, 0.1f), DARK);
            r.draw(r.cube, r.m(b).translate(0.11f * s, 0.7f, 0).rotateX(swing * s).translate(0, -0.68f, 0.05f).scale(0.13f, 0.07f, 0.24f), RED);
        }
        // etek (iki kat) + kuşak
        r.draw(r.cone, r.m(b).translate(0, 0.78f + bob, 0).scale(0.78f, 0.72f, 0.78f), RED);
        r.draw(r.cone, r.m(b).translate(0, 0.86f + bob, 0).scale(0.6f, 0.55f, 0.6f), DARK);
        r.draw(r.cyl, r.m(b).translate(0, 0.43f + bob, 0).scale(0.8f, 0.05f, 0.8f), GOLD, 0.2f);
        r.draw(r.cube, r.m(b).translate(0, 1.2f + bob, 0).scale(0.32f, 0.38f, 0.2f), RED);
        r.draw(r.cube, r.m(b).translate(0, 1.03f + bob, 0).scale(0.36f, 0.09f, 0.24f), GOLD, 0.3f);
        r.draw(r.cube, r.m(b).translate(0, 1.03f + bob, -0.16f).rotateX(0.4f).translate(0, -0.25f, 0).scale(0.12f, 0.5f, 0.03f), GOLD, 0.2f);
        r.draw(r.cube, r.m(b).translate(0, 1.3f + bob, 0.105f).scale(0.12f, 0.16f, 0.01f), DARK);
        // kafa, saç topuzu, firkete
        r.draw(r.sphere, r.m(b).translate(0, 1.56f + bob, 0).scale(0.34f), SKIN);
        r.draw(r.sphere, r.m(b).translate(-0.07f, 1.58f + bob, 0.15f).scale(0.055f), 0xff2a4a, 1f);
        r.draw(r.sphere, r.m(b).translate(0.07f, 1.58f + bob, 0.15f).scale(0.055f), 0xff2a4a, 1f);
        r.draw(r.sphere, r.m(b).translate(0, 1.63f + bob, -0.04f).scale(0.39f, 0.33f, 0.39f), HAIR);
        r.draw(r.sphere, r.m(b).translate(0, 1.86f + bob, -0.12f).scale(0.24f), HAIR);
        r.draw(r.cyl, r.m(b).translate(0.05f, 1.9f + bob, -0.12f).rotateZ(1.1f).scale(0.03f, 0.55f, 0.03f), GOLD, 0.4f);
        r.draw(r.sphere, r.m(b).translate(0.28f, 2.0f + bob, -0.12f).scale(0.07f), 0xff2a4a, 1f);
        r.draw(r.cube, r.m(b).translate(0, 1.72f + bob, -0.3f).rotateX(0.5f).translate(0, -0.25f, 0).scale(0.16f, 0.5f, 0.02f), RED);
        // kollar ve açık yelpazeler
        for (int s = -1; s <= 1; s += 2) {
            float lift = act ? -1.5f : -0.7f - (s < 0 ? swing * 0.3f : 0);
            float out = act ? 0.9f * s : 0.25f * s;
            r.draw(r.cyl, r.m(b).translate(0.21f * s, 1.32f + bob, 0).rotateZ(out).rotateX(lift).translate(0, -0.22f, 0).scale(0.075f, 0.44f, 0.075f), SKIN);
            hand.set(b).translate(0.21f * s, 1.32f + bob, 0).rotateZ(out).rotateX(lift).translate(0, -0.46f, 0).rotateX((float) Math.PI).rotateY(s * 0.3f);
            for (int k = -3; k <= 3; k++)
                r.draw(r.cube, r.m(hand).rotateZ(k * 0.24f).translate(0, 0.3f, 0).scale(0.06f, 0.6f, 0.015f), (k & 1) == 0 ? RED : DARK);
            r.draw(r.sphere, r.m(hand).scale(0.08f), GOLD, 0.4f);
        }
        // dans: etrafta dönen yapraklar
        if (danceT > 0) {
            for (int i = 0; i < 6; i++) {
                double a = t * 5 + i * Math.PI / 3;
                r.draw(r.sphere, r.m(base).translate((float) Math.cos(a) * 1.1f, 0.6f + (i % 3) * 0.5f, (float) Math.sin(a) * 1.1f).scale(0.22f, 0.06f, 0.14f), PINK, 1f);
            }
        }
    }
}
