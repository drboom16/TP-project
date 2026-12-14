package com.blitzdefence.combat;

import com.blitzdefence.config.GameConfig;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * DONE — example tests for the enemy↔defense interaction resolved over reload timing.
 */
class DuelServiceTest {

    private final DuelService duelService = new DuelService(GameConfig.defaults());

    @Test
    void standardGunNeedsTwoShotsAndThreeSecondsToKillALightBomber() {
        // Light bomber 20 hp; standard gun 10 dmg, 3s reload.
        DuelResult result = duelService.duel("standard", "light");

        assertThat(result.shotsToDestroy()).isEqualTo(2);   // 10 + 10 >= 20
        assertThat(result.secondsToDestroy()).isEqualTo(3.0); // first shot t=0, second after one reload
        assertThat(result.destroyed()).isTrue();
    }

    @Test
    void lightGunChipsDownALightBomberOverTwentyShots() {
        // Light bomber 20 hp; light gun 1 dmg, 0.5s reload => 20 shots, 19 reloads.
        DuelResult result = duelService.duel("light", "light");

        assertThat(result.shotsToDestroy()).isEqualTo(20);
        assertThat(result.secondsToDestroy()).isEqualTo(9.5);
    }

    @Test
    void heavyGunOneShotsNothingButKillsAStandardInTwo() {
        // Standard bomber 40 hp; heavy gun 25 dmg, 6s reload => 2 shots (25+25>=40), 6s.
        DuelResult result = duelService.duel("heavy", "standard");

        assertThat(result.shotsToDestroy()).isEqualTo(2);
        assertThat(result.secondsToDestroy()).isEqualTo(6.0);
    }

    @Test
    void unknownIdsAreRejected() {
        assertThatThrownBy(() -> duelService.duel("railgun", "light"))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> duelService.duel("light", "ufo"))
                .isInstanceOf(IllegalArgumentException.class);
    }
}
