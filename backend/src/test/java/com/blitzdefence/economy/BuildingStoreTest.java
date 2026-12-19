package com.blitzdefence.economy;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class BuildingStoreTest {

    private final BuildingStore store = new BuildingStore();

    private static BuildingPlacement farmAt(int col, int row) {
        return new BuildingPlacement(col, row, new PlacedBuilding("farm", 0, 100, new FoodFarm(), 1L));
    }

    @Test
    void addedBuildingsAreListedForTheirSessionOnly() {
        store.add(1L, farmAt(0, 0));
        store.add(1L, farmAt(1, 0));
        store.add(2L, farmAt(5, 5));

        assertThat(store.list(1L)).extracting(BuildingPlacement::col).containsExactly(0, 1);
        assertThat(store.list(2L)).hasSize(1);
        assertThat(store.list(99L)).isEmpty();
    }

    @Test
    void addRefusesATakenTile() {
        assertThat(store.add(1L, farmAt(3, 4))).isTrue();
        assertThat(store.add(1L, farmAt(3, 4))).isFalse();
        assertThat(store.list(1L)).hasSize(1);
    }

    @Test
    void listIsAReadOnlyCopy() {
        store.add(1L, farmAt(0, 0));
        List<BuildingPlacement> listed = store.list(1L);

        assertThatThrownBy(() -> listed.add(farmAt(1, 1)))
                .isInstanceOf(UnsupportedOperationException.class);
        store.add(1L, farmAt(2, 2));
        assertThat(listed).hasSize(1);
    }

    @Test
    void removeTakesTheBuildingOffItsTile() {
        BuildingPlacement farm = farmAt(3, 4);
        store.add(1L, farm);

        assertThat(store.remove(1L, 3, 4)).contains(farm);
        assertThat(store.list(1L)).isEmpty();
        assertThat(store.remove(1L, 3, 4)).isEmpty();
    }

    @Test
    void clearEmptiesOnlyThatSession() {
        store.add(1L, farmAt(0, 0));
        store.add(2L, farmAt(0, 0));

        store.clear(1L);

        assertThat(store.list(1L)).isEmpty();
        assertThat(store.list(2L)).hasSize(1);
    }
}
