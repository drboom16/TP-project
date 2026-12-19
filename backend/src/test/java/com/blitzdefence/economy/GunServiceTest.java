package com.blitzdefence.economy;

import com.blitzdefence.config.GameConfig;
import com.blitzdefence.domain.GameSession;
import com.blitzdefence.domain.GameStatus;
import com.blitzdefence.repository.GameSessionRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.NoSuchElementException;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/** Default gun costs: light 200, standard 750, heavy 4,000 steel. Selling refunds 50%. */
class GunServiceTest {

    private static final long SESSION = 1L;

    private final GameConfig config = GameConfig.defaults();
    private final GameSessionRepository sessions = mock(GameSessionRepository.class);
    private final GunStore guns = new GunStore();
    private final BuildingStore buildings = new BuildingStore();
    private final GunService service =
            new GunService(config, new BuildService(config), sessions, guns, buildings);

    private GameSession game;

    @BeforeEach
    void setUp() {
        game = session(1_000, GameStatus.IN_PROGRESS);
        when(sessions.findById(SESSION)).thenReturn(Optional.of(game));
        when(sessions.saveAndFlush(any(GameSession.class))).thenAnswer(i -> i.getArgument(0));
    }

    private static GameSession session(long steel, GameStatus status) {
        return new GameSession("Player1", 1, 100, 1_000, steel, 1_000, 500, status);
    }

    @Test
    void placingAGunPaysItsSteelAndStoresIt() {
        GunService.Result result = service.place(SESSION, 4, 7, "standard");

        assertThat(game.getSteel()).isEqualTo(250);
        assertThat(result.session()).isSameAs(game);
        assertThat(result.gun()).isEqualTo(new GunPlacement(4, 7, new PlacedGun("standard", 0, 0, 750)));
        assertThat(guns.list(SESSION)).containsExactly(result.gun());
        verify(sessions).saveAndFlush(game);
    }

    @Test
    void aGunCanBePlacedWithExactlyEnoughSteel() {
        game.setSteel(200);

        service.place(SESSION, 0, 0, "light");

        assertThat(game.getSteel()).isZero();
    }

    @Test
    void notEnoughSteelIsRefusedAndChangesNothing() {
        assertThatThrownBy(() -> service.place(SESSION, 4, 7, "heavy"))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("Not enough steel");

        assertThat(game.getSteel()).isEqualTo(1_000);
        assertThat(guns.list(SESSION)).isEmpty();
        verify(sessions, never()).saveAndFlush(any());
    }

    @Test
    void aTileWithAGunIsRefused() {
        service.place(SESSION, 4, 7, "light");

        assertThatThrownBy(() -> service.place(SESSION, 4, 7, "light"))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("already taken");
        assertThat(game.getSteel()).isEqualTo(800);
    }

    @Test
    void aTileWithABuildingIsRefused() {
        buildings.add(SESSION, new BuildingPlacement(4, 7,
                new PlacedBuilding("farm", 0, 100, new FoodFarm(), SESSION)));

        assertThatThrownBy(() -> service.place(SESSION, 4, 7, "light"))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("already taken");
        assertThat(guns.list(SESSION)).isEmpty();
    }

    @Test
    void anUnknownGunIsABadRequest() {
        assertThatThrownBy(() -> service.place(SESSION, 0, 0, "railgun"))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("railgun");
    }

    @Test
    void aMissingSessionIsNotFound() {
        when(sessions.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.place(99L, 0, 0, "light"))
                .isInstanceOf(NoSuchElementException.class);
    }

    @Test
    void aLostGameCannotPlaceGuns() {
        game.setStatus(GameStatus.LOST);

        assertThatThrownBy(() -> service.place(SESSION, 0, 0, "light"))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("lost");
    }

    @Test
    void aWonGameCanStillPlaceGunsInEndlessMode() {
        game.setStatus(GameStatus.WON);

        service.place(SESSION, 0, 0, "light");

        assertThat(guns.list(SESSION)).hasSize(1);
    }

    @Test
    void sellingRefundsHalfTheSteelAndRemovesTheGun() {
        service.place(SESSION, 4, 7, "standard");

        GunService.Result result = service.sell(SESSION, 4, 7);

        assertThat(game.getSteel()).isEqualTo(250 + 375);
        assertThat(result.gun().gun().gunId()).isEqualTo("standard");
        assertThat(guns.list(SESSION)).isEmpty();
    }

    @Test
    void sellingAnEmptyTileIsNotFound() {
        assertThatThrownBy(() -> service.sell(SESSION, 4, 7))
                .isInstanceOf(NoSuchElementException.class);
        assertThat(game.getSteel()).isEqualTo(1_000);
    }

    @Test
    void gunsAreKeptPerSession() {
        GameSession other = session(1_000, GameStatus.IN_PROGRESS);
        when(sessions.findById(2L)).thenReturn(Optional.of(other));

        service.place(SESSION, 4, 7, "light");
        service.place(2L, 4, 7, "light");

        assertThat(service.list(SESSION)).hasSize(1);
        assertThat(service.list(2L)).hasSize(1);
    }
}
