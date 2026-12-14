package com.blitzdefence.combat;

import com.blitzdefence.config.GameConfig;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * DONE — example tests for the enemy entity.
 */
class BomberTest {

    @Test
    void buildsFromConfigSpec() {
        GameConfig.BomberSpec light = GameConfig.defaults().bombers().get(0);
        Bomber bomber = new Bomber(light);
        assertThat(bomber.typeId()).isEqualTo("light");
        assertThat(bomber.hp()).isEqualTo(20);
        assertThat(bomber.bombDamage()).isEqualTo(5);
        assertThat(bomber.isDestroyed()).isFalse();
    }

    @Test
    void takingDamageReducesHpAndNeverGoesNegative() {
        Bomber bomber = new Bomber("light", 20, 5, 0.75);
        bomber.takeDamage(15);
        assertThat(bomber.hp()).isEqualTo(5);
        bomber.takeDamage(999);
        assertThat(bomber.hp()).isZero();
        assertThat(bomber.isDestroyed()).isTrue();
    }

    @Test
    void advanceMovesTheBomberBySpeedTimesTime() {
        Bomber bomber = new Bomber("standard", 40, 10, 1.0);
        bomber.advance(2.5);
        assertThat(bomber.progressTiles()).isEqualTo(2.5);
    }

    @Test
    void negativeDamageIsRejected() {
        Bomber bomber = new Bomber("light", 20, 5, 0.75);
        assertThatThrownBy(() -> bomber.takeDamage(-1))
                .isInstanceOf(IllegalArgumentException.class);
    }
}
