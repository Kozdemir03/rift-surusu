package swarm;

enum EnemyKind {
    //          can   hız   hasar yarıçap xp  renk      ad
    MINION(20, 3.2f, 8, 0.55f, 1, 0x8a4dd6, "Minyon"),
    RUNNER(14, 5.4f, 6, 0.45f, 1, 0xe8613a, "Koşucu"),
    BRUTE(120, 2.3f, 18, 1.0f, 4, 0x3a4f9e, "İri Dev"),
    SPITTER(32, 3.0f, 10, 0.6f, 2, 0x5cc44a, "Tükürücü"),
    GUARDIAN(80, 2.4f, 10, 0.85f, 3, 0x3fa7c9, "Muhafız"),
    BOMBER(22, 4.4f, 30, 0.55f, 2, 0xff6a2a, "Bombacı"),
    CHARGER(65, 3.0f, 18, 0.8f, 3, 0xc0392b, "Hücumcu"),
    SPLITTER(130, 2.2f, 14, 1.15f, 4, 0x7ac74f, "Bölünen"),
    SPLITLING(26, 4.0f, 7, 0.5f, 1, 0x9be07a, "Yavru"),
    RIFTMAGE(55, 2.6f, 16, 0.7f, 4, 0xd04aff, "Yarık Büyücüsü"),
    BOSS(12000, 2.9f, 28, 2.6f, 0, 0x5a1a7a, "Void Titanı");

    final float hp, speed, dmg, radius;
    final int xp, color;
    final String label;

    EnemyKind(float hp, float speed, float dmg, float radius, int xp, int color, String label) {
        this.hp = hp; this.speed = speed; this.dmg = dmg; this.radius = radius; this.xp = xp; this.color = color; this.label = label;
    }
}
