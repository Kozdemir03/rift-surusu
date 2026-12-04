package swarm;

import java.util.HashSet;

final class Zone {
    float x, z, radius, life, max, slow;
    int color;
    Runnable onEnd;
    Player owner;
    float dps, tick;
    boolean dead;
}
