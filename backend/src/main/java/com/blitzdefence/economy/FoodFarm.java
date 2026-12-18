package com.blitzdefence.economy;
import com.blitzdefence.domain.ResourceType;

public class FoodFarm implements Produceable {
    private Farm theFarm;

    public FoodFarm() {
        this.theFarm = new Farm(100);

    }

    public void produce(ResourceBank bank) {
        if (bank.get(ResourceType.COAL) > 0) {
            bank.add(ResourceType.FOOD, theFarm.getProduces());
        } else {
            bank.add(ResourceType.FOOD, (long) (theFarm.getProduces() * 0.25));
        }
    }

    public void plantEfficiencyLevel(ResourceBank bank, PlacedBuilding theBuilding, BuildingStore theMap) {
        theFarm.plantEfficiencyLevel(bank, theBuilding, theMap, this);
    }
}
