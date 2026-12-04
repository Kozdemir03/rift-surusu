package swarm;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

/**
 * Seviye atlama kartı. Her yükseltmenin bir üst seviyesi (max) vardır; o seviyeye ulaşınca:
 * - silahlar/ana yetenekler EVRİMLEŞİR (evoName/evoDesc), oynanışı değiştiren yeni bir forma geçer;
 * - statlar bir MAX ödülü verir (maxDesc).
 */
final class Upgrade {
    final String id, name, desc;
    final int max, color;
    final Consumer<Player> apply;
    String maxDesc, evoName, evoDesc;
    Consumer<Player> onMax;

    Upgrade(String id, String name, String desc, int max, int color, Consumer<Player> apply) {
        this.id = id; this.name = name; this.desc = desc; this.max = max; this.color = color; this.apply = apply;
    }

    /** Stat MAX ödülü. */
    Upgrade max(String maxDesc, Consumer<Player> onMax) {
        this.maxDesc = maxDesc;
        this.onMax = onMax;
        return this;
    }

    /** Silah/yetenek evrimi. */
    Upgrade evo(String evoName, String evoDesc, Consumer<Player> onMax) {
        this.evoName = evoName;
        this.evoDesc = evoDesc;
        this.onMax = onMax;
        return this;
    }

    Upgrade evo(String evoName, String evoDesc) { return evo(evoName, evoDesc, null); }

    boolean isWeapon() { return WEAPONS.contains(id); }

    static final List<String> WEAPONS = List.of("blades", "chain", "aura", "hilal", "meteor", "mizrak", "diken");
    private static final java.util.Set<String> GENERIC_IDS = new java.util.HashSet<>();

    static boolean isGeneric(String id) {
        if (GENERIC_IDS.isEmpty()) for (Upgrade u : generic()) GENERIC_IDS.add(u.id);
        return GENERIC_IDS.contains(id);
    }

    static List<Upgrade> generic() {
        List<Upgrade> l = new ArrayList<>();
        // ---- statlar (MAX ödüllü)
        l.add(new Upgrade("guc", "Güç", "Tüm hasarın +%15 artar.", 8, 0xffe05a5a, p -> p.dmgMult += 0.15f)
                .max("Yıkım: kritik vuruşlar küçük bir patlama yaratır.", p -> p.critBoom = true));
        l.add(new Upgrade("hiz", "Saldırı Hızı", "Temel saldırı hızı +%15.", 8, 0xffffb347, p -> p.asMult += 0.15f)
                .max("Hiddet: +%25 ekstra saldırı hızı.", p -> p.asMult += 0.25f));
        l.add(new Upgrade("kosu", "Çeviklik", "Hareket hızı +%8.", 5, 0xff7fe0ff, p -> p.speed *= 1.08f)
                .max("Rüzgar Gibi: hareket ederken %15 daha az hasar alırsın.", p -> p.moveDR = 0.15f));
        l.add(new Upgrade("can", "Dayanıklılık", "Maks. can +25 ve anında 25 can.", 8, 0xff5ad17a, p -> {
            p.maxHp += 25;
            p.heal(25);
        }).max("İkinci Şans: bir kez ölümden %50 canla dönersin.", p -> p.secondChance = true));
        l.add(new Upgrade("yenile", "Yenilenme", "Saniyede +0.8 can yenilenir.", 5, 0xff3fbf6a, p -> p.regen += 0.8f)
                .max("Dirilik: canın %35'in altındayken yenilenme 3 katına çıkar.", p -> p.lowRegen = true));
        l.add(new Upgrade("miknatis", "Mıknatıs", "Tecrübe toplama alanı +%35.", 4, 0xff6aa8ff, p -> p.pickup *= 1.35f)
                .max("Çekim Alanı: her 20 sn haritadaki tüm tecrübe sana uçar.", p -> p.autoMagnet = true));
        l.add(new Upgrade("odak", "Odak", "Tüm yetenek bekleme süreleri -%8.", 5, 0xffb07aff, p -> p.cdMult *= 0.92f)
                .max("Akış: yetenek kullanınca 2 sn boyunca +%25 hareket hızı.", p -> p.castHaste = true));
        l.add(new Upgrade("alan", "Etki Alanı", "Patlamalar ve alan etkileri +%12 büyür.", 5, 0xffff8ad8, p -> p.area += 0.12f)
                .max("Geniş Ufuk: +%20 ekstra alan.", p -> p.area += 0.2f));
        l.add(new Upgrade("zirh", "Zırh", "Alınan hasar -%6.", 5, 0xffa0a8b8, p -> p.armor += 0.06f)
                .max("Kale: sana dokunan düşmanlar 25 hasar alır.", p -> p.thorns += 25));
        l.add(new Upgrade("krit", "Kritik Vuruş", "Kritik şansı +%8 (kritik = 2x hasar).", 5, 0xffffd84a, p -> p.crit += 0.08f)
                .max("Ölümcül: kritik hasarı 2x yerine 3x.", p -> p.critMult = 3));
        l.add(new Upgrade("coklu", "Çoklu Atış", "Temel saldırılar +1 mermi daha atar.", 3, 0xffff6fb0, p -> p.projBonus++)
                .max("Delici: tüm mermilerin +1 düşmanı delip geçer.", p -> p.pierceBonus = 1));
        // ---- yeni pasifler
        l.add(new Upgrade("vampir", "Vampirlik", "Verdiğin hasarın %2'si can olarak döner (saniyelik sınırlı).", 5, 0xffc0304a, p -> p.lifesteal += 0.02f)
                .max("Kan Emici: can çalma sınırı 2 katına çıkar.", p -> p.lsCapMult = 2));
        l.add(new Upgrade("bilge", "Bilgelik", "Topladığın tecrübe +%15.", 3, 0xff9ad0ff, p -> p.xpMult += 0.15f)
                .max("Seçici: seviye atlayınca 3 yerine 4 kart görürsün.", p -> p.extraChoice = 1));
        l.add(new Upgrade("uzak", "Uzak Atış", "Mermi menzili ve hızı +%12.", 5, 0xffd8c08a, p -> p.projRange += 0.12f)
                .max("Keskin Nişan: +%20 ekstra menzil ve hız.", p -> p.projRange += 0.2f));
        // ---- genel silahlar (MAX'ta evrim)
        l.add(new Upgrade("blades", "Dönen Kılıçlar", "Etrafında dönen kılıçlar. Her seviye +1 kılıç ve daha çok hasar.", 5, 0xffd0d8e8, p -> { })
                .evo("Kılıç Fırtınası", "12 kılıç, dalgalanan yarıçap, +%50 hasar."));
        l.add(new Upgrade("chain", "Şimşek Zinciri", "Düzenli olarak düşmandan düşmana sıçrayan şimşek.", 5, 0xff9fdcff, p -> { })
                .evo("Fırtına Çekirdeği", "0.6 sn'de bir çakar, 8 kez sıçrar, vurduğunu sersemletir."));
        l.add(new Upgrade("aura", "Buz Halkası", "Yakındaki düşmanlara sürekli hasar ve %30 yavaşlatma.", 5, 0xff7fd8ff, p -> { })
                .evo("Mutlak Sıfır", "Alan +%30; 2.5 sn'de bir içindekileri donduran dalga."));
        l.add(new Upgrade("hilal", "Hilal Bıçağı", "En yakın düşmana fırlatılıp geri dönen, her şeyi delen bıçak.", 5, 0xffe8e0c0, p -> { })
                .evo("Çifte Hilal", "4 yöne aynı anda 4 hilal, +%50 hasar."));
        l.add(new Upgrade("meteor", "Meteor", "Düşman kalabalığına düzenli aralıklarla meteor düşer.", 5, 0xffff8a1a, p -> { })
                .evo("Kıyamet", "Her seferde 5 meteor; düştükleri yer 2.5 sn yanar."));
        l.add(new Upgrade("mizrak", "Ruh Mızrağı", "En dayanıklı düşmana (elit/boss) yüksek hasarlı mızrak.", 5, 0xff7ff9e0, p -> { })
                .evo("Yıldız Kırıcı", "Her şeyi delip geçer, +%60 hasar."));
        l.add(new Upgrade("diken", "Diken Zırhı", "Dokunan düşmanlar hasar alır; hasar alınca etrafa diken dalgası.", 5, 0xff9a7a5a, p -> { })
                .evo("Demir Bakire", "2 sn'de bir kendiliğinden büyük diken dalgası, alınan hasar -%10.", p -> p.armor += 0.1f));
        return l;
    }

    static Upgrade fallback() {
        return new Upgrade("iksir", "Can İksiri", "Canının %40'ını yenile.", 9999, 0xffff5a7a, p -> p.heal(p.maxHp * 0.4f));
    }
}
