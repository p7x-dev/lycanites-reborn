package com.lycanitesreborn.fabric;

import static com.lycanitesreborn.fabric.HealerMind.Aid.*;

public final class HealerMindTest {
    private static HealerMind.Danger danger(int hp, int enemies) {
        return new HealerMind.Danger(hp / 20f, hp, enemies, false, false, false, false);
    }

    public static void main(String[] args) {
        var mind = new HealerMind();
        var home = new HealerMind.Site("overworld", 0, 64, 0);
        var away = new HealerMind.Site("overworld", 20, 64, 0);
        mind.hit(1, 15, "mob", true);
        mind.suspendObservation();
        assert mind.assess(4, danger(3, 0), home) == NONE;
        assert mind.assess(8, danger(7, 2), home) == WEAKEN;
        assert mind.assess(20, danger(2, 2), home) == RESCUE;
        mind.suspendObservation();
        assert mind.lastAid == 8 && mind.escalated;
        assert mind.assess(32, danger(2, 2), home) == NONE;
        assert mind.assess(1300, new HealerMind.Danger(.3f, 6, 0, true, false, false, false), home) == RESCUE;
        assert mind.assess(2600, danger(6, 1), home) == PROTECT;
        for (int i = 1; i <= 7; i++) {
            long now = 4000 + i * 1300L;
            mind.assess(now - 300, danger(20, 0), home);
            for (int j = 0; j < 3; j++) mind.hit(now + j * 12, 4, "self_shot", false);
            assert mind.assess(now + 24, danger(3, i <= 3 ? 1 : 0), home) == (i == 7 ? LEAVE : RESCUE);
        }
        var fire = new HealerMind.Danger(.3f, 6, 0, true, false, false, false);
        for (int mode = 0; mode < 7; mode++) {
            mind = new HealerMind();
            for (int i = 1; i <= 4; i++) {
                long t = i * (mode == 3 ? 2000L : 1300L);
                mind.assess(t - 300, danger(20, 0), mode == 1 ? home : away);
                if (mode == 6 && i > 1) {
                    for (long tick = t - 260; tick < t; tick += 4)
                        assert mind.assess(tick, new HealerMind.Danger(.7f, 14, 0, true, false, false, false), home) == NONE;
                }
                if (mode == 2) mind.hit(t - 10, 3, "mob", true);
                var site = mode == 4 && i % 2 == 0 ? new HealerMind.Site("end", 0, 64, 0) : home;
                var crisis = mode == 5 && i % 2 == 0
                    ? new HealerMind.Danger(.3f, 6, 0, false, true, false, false) : fire;
                assert mind.assess(t, crisis, site) == (mode == 0 && i == 4 ? LEAVE : RESCUE);
            }
        }
    }
}
