package com.blitzdefence.combat;

import org.junit.jupiter.api.Test;

import com.blitzdefence.config.GameConfig;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * DONE — example tests for the defense entity and the interaction rules (range, reload,
 * targeting, firing).
 */
class GunTest {

    // Standard QF 3.7-inch: 10 damage, 3s reload, range 4, placed at tile 0.
    private Gun standardGun() {
        return new Gun(GameConfig.defaults().guns().get(1), 0);
    }

    @Test
    void firingAppliesDamageAndStartsReload() {
        Gun gun = standardGun();
        Bomber bomber = new Bomber("light", 20, 5, 0.75); // at tile 0, in range

        boolean destroyed = gun.fireAt(bomber);

        assertThat(destroyed).isFalse();
        assertThat(bomber.hp()).isEqualTo(10);
        assertThat(gun.isReady()).isFalse();
    }

    @Test
    void cannotFireWhileReloadingUntilEnoughTimePasses() {
        Gun gun = standardGun();
        Bomber bomber = new Bomber("standard", 40, 10, 1.0);

        gun.fireAt(bomber);
        assertThatThrownBy(() -> gun.fireAt(bomber)).isInstanceOf(IllegalStateException.class);

        gun.tick(2.0);
        assertThat(gun.isReady()).isFalse();
        gun.tick(1.0); // 3s total == reload time
        assertThat(gun.isReady()).isTrue();
        assertThat(gun.fireAt(bomber)).isFalse(); // fires again, now at 20 hp
        assertThat(bomber.hp()).isEqualTo(20);
    }

    @Test
    void outOfRangeTargetsCannotBeHit() {
        Gun gun = standardGun(); // range 4 at tile 0
        Bomber far = new Bomber("light", 20, 5, 0.75);
        far.advance(10.0); // now at tile 10, well outside range 4

        assertThat(gun.inRange(far)).isFalse();
        assertThatThrownBy(() -> gun.fireAt(far)).isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void targetingPicksTheBomberFurthestAlongTheCorridor() {
        Gun gun = standardGun(); // range 4 at tile 0
        Bomber near = new Bomber("light", 20, 5, 0.75);   // tile 0
        Bomber mid = new Bomber("light", 20, 5, 0.75);
        mid.advance(2.0);                                  // tile 2
        Bomber outOfRange = new Bomber("light", 20, 5, 0.75);
        outOfRange.advance(9.0);                           // tile 9 (ignored: out of range)

        assertThat(gun.pickTarget(List.of(near, mid, outOfRange))).contains(mid);
    }

    @Test
    void destroyedBombersAreNotTargeted() {
        Gun gun = standardGun();
        Bomber dead = new Bomber("light", 20, 5, 0.75);
        dead.takeDamage(20);

        assertThat(gun.pickTarget(List.of(dead))).isEmpty();
    }
}
