package com.blitzdefence.wave;

import com.blitzdefence.config.GameConfig;
import org.junit.jupiter.api.Test;

import java.util.Random;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * DONE — a complete example test for the wave logic. Mirror this style when you test the
 * economy.
 */
class WaveServiceTest {

    private final WaveService waveService = new WaveService(GameConfig.defaults());

    @Test
    void scriptedWavesMatchTheSpecTable() {
        Wave wave5 = waveService.waveFor(5);

        assertThat(wave5.light()).isEqualTo(2);
        assertThat(wave5.standard()).isEqualTo(2);
        assertThat(wave5.heavy()).isEqualTo(1);
        assertThat(wave5.totalPower()).isEqualTo(13);
        assertThat(wave5.endless()).isFalse();
        assertThat(wave5.bomberCount()).isEqualTo(5);
        assertThat(wave5.typeSequence()).hasSize(5);
    }

    @Test
    void wave10IsTheLastScriptedWave() {
        assertThat(waveService.waveFor(10).endless()).isFalse();
        assertThat(waveService.waveFor(11).endless()).isTrue();
    }

    @Test
    void endlessPowerGrowsTenPercentRoundedUp() {
        // Wave 10 power is 37. Wave 11 = ceil(37 * 1.1) = 41. Wave 12 = ceil(41 * 1.1) = 46.
        assertThat(waveService.totalPowerFor(10)).isEqualTo(37);
        assertThat(waveService.totalPowerFor(11)).isEqualTo(41);
        assertThat(waveService.totalPowerFor(12)).isEqualTo(46);
    }

    @Test
    void generatedWaveSpendsExactlyItsPowerBudget() {
        Wave wave = waveService.generate(11, new Random(1));

        int power = wave.light() * GameConfig.POWER_LIGHT
                + wave.standard() * GameConfig.POWER_STANDARD
                + wave.heavy() * GameConfig.POWER_HEAVY;

        assertThat(power).isEqualTo(wave.totalPower());
        assertThat(wave.totalPower()).isEqualTo(waveService.totalPowerFor(11));
        assertThat(wave.typeSequence()).hasSize(wave.bomberCount());
    }

    @Test
    void sameWaveNumberIsReproducible() {
        Wave a = waveService.waveFor(15);
        Wave b = waveService.waveFor(15);
        assertThat(a).isEqualTo(b);
    }

    @Test
    void waveNumberMustBePositive() {
        assertThatThrownBy(() -> waveService.waveFor(0))
                .isInstanceOf(IllegalArgumentException.class);
    }
}
