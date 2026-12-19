package com.blitzdefence.economy;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class GunStoreTest {

    private final GunStore store = new GunStore();

    private static GunPlacement gunAt(int col, int row) {
        return new GunPlacement(col, row, new PlacedGun("light", 0, 0, 200));
    }

    @Test
    void addedGunsAreListedForTheirSessionOnly() {
        store.add(1L, gunAt(0, 0));
        store.add(1L, gunAt(1, 0));
        store.add(2L, gunAt(5, 5));

        assertThat(store.list(1L)).extracting(GunPlacement::col).containsExactly(0, 1);
        assertThat(store.list(2L)).hasSize(1);
        assertThat(store.list(99L)).isEmpty();
    }

    @Test
    void addRefusesATakenTile() {
        assertThat(store.add(1L, gunAt(3, 4))).isTrue();
        assertThat(store.add(1L, gunAt(3, 4))).isFalse();
        assertThat(store.list(1L)).hasSize(1);
    }

    @Test
    void listIsAReadOnlyCopy() {
        store.add(1L, gunAt(0, 0));
        List<GunPlacement> listed = store.list(1L);

        assertThatThrownBy(() -> listed.add(gunAt(1, 1)))
                .isInstanceOf(UnsupportedOperationException.class);
        store.add(1L, gunAt(2, 2));
        assertThat(listed).hasSize(1);
    }

    @Test
    void removeTakesTheGunOffItsTile() {
        GunPlacement gun = gunAt(3, 4);
        store.add(1L, gun);

        assertThat(store.remove(1L, 3, 4)).contains(gun);
        assertThat(store.list(1L)).isEmpty();
        assertThat(store.remove(1L, 3, 4)).isEmpty();
    }

    @Test
    void clearEmptiesOnlyThatSession() {
        store.add(1L, gunAt(0, 0));
        store.add(2L, gunAt(0, 0));

        store.clear(1L);

        assertThat(store.list(1L)).isEmpty();
        assertThat(store.list(2L)).hasSize(1);
    }
}
