package com.blitzdefence.economy;

/** A {@link PlacedGun} standing on map tile ({@code col}, {@code row}). */
public record GunPlacement(int col, int row, PlacedGun gun) {
}
