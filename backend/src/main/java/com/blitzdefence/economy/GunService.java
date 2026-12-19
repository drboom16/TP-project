package com.blitzdefence.economy;

import com.blitzdefence.config.GameConfig;
import com.blitzdefence.domain.GameSession;
import com.blitzdefence.domain.GameStatus;
import com.blitzdefence.repository.GameSessionRepository;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.NoSuchElementException;

/**
 * Places and sells guns for a game session, paying for them from the session's steel.
 *
 * <p>Failures use plain Java exceptions, which {@code GunController} maps to HTTP statuses:
 * {@link IllegalArgumentException} (bad request), {@link NoSuchElementException} (not found)
 * and {@link IllegalStateException} (the game's current state does not allow it).</p>
 */
@Service
public class GunService {

    /** The gun that was placed or sold, and the session after paying for or refunding it. */
    public record Result(GunPlacement gun, GameSession session) {}

    private final GameConfig config;
    private final BuildService buildService;
    private final GameSessionRepository sessions;
    private final GunStore guns;
    private final BuildingStore buildings;

    public GunService(
            GameConfig config,
            BuildService buildService,
            GameSessionRepository sessions,
            GunStore guns,
            BuildingStore buildings) {
        this.config = config;
        this.buildService = buildService;
        this.sessions = sessions;
        this.guns = guns;
        this.buildings = buildings;
    }

    public List<GunPlacement> list(long sessionId) {
        return guns.list(sessionId);
    }

    // synchronized so the free-tile and steel checks cannot be raced by a second request
    public synchronized Result place(long sessionId, int col, int row, String gunId) {
        GameConfig.GunSpec spec = findGun(gunId);
        GameSession session = playableSession(sessionId);
        if (guns.find(sessionId, col, row).isPresent()
                || buildings.find(sessionId, col, row).isPresent()) {
            throw new IllegalStateException("Tile (" + col + ", " + row + ") is already taken");
        }
        if (session.getSteel() < spec.costSteel()) {
            throw new IllegalStateException(
                    "Not enough steel: need " + spec.costSteel() + ", have " + session.getSteel());
        }

        session.setSteel(session.getSteel() - spec.costSteel());
        GameSession saved = sessions.saveAndFlush(session);
        GunPlacement placement =
                new GunPlacement(col, row, new PlacedGun(gunId, 0, 0, spec.costSteel()));
        guns.add(sessionId, placement);
        return new Result(placement, saved);
    }

    /** Sells the gun on the tile for {@code scrapRefundFraction} of the steel spent on it. */
    public synchronized Result sell(long sessionId, int col, int row) {
        GameSession session = playableSession(sessionId);
        GunPlacement placement = guns.find(sessionId, col, row)
                .orElseThrow(() -> new NoSuchElementException(
                        "No gun at (" + col + ", " + row + ")"));

        Cost refund = buildService.sellRefund(Cost.steel(placement.gun().totalSteelSpent()));
        session.setSteel(session.getSteel() + refund.steel());
        GameSession saved = sessions.saveAndFlush(session);
        guns.remove(sessionId, col, row);
        return new Result(placement, saved);
    }

    /** A session that exists and is not lost; a WON session is still playable in endless mode. */
    private GameSession playableSession(long sessionId) {
        GameSession session = sessions.findById(sessionId)
                .orElseThrow(() -> new NoSuchElementException("No game session " + sessionId));
        if (session.getStatus() == GameStatus.LOST) {
            throw new IllegalStateException("Game session " + sessionId + " is already lost");
        }
        return session;
    }

    private GameConfig.GunSpec findGun(String gunId) {
        return config.guns().stream()
                .filter(gun -> gun.id().equals(gunId))
                .findFirst()
                .orElseThrow(() -> new IllegalArgumentException("Unknown gun id: " + gunId));
    }
}
