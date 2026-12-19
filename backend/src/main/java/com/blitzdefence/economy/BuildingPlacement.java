package com.blitzdefence.economy;

/** A {@link PlacedBuilding} standing on map tile ({@code col}, {@code row}). */
public record BuildingPlacement(int col, int row, PlacedBuilding building) {
}
