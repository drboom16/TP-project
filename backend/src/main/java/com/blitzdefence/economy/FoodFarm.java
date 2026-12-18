package com.blitzdefence.economy;
import com.blitzdefence.domain.ResourceType;

public class FoodFarm implements Produceable {
    public void produce(ResourceBank bank) {
        if (bank.get(ResourceType.COAL) > 0) {
            bank.add(ResourceType.FOOD, 1000);
        } else {
            bank.add(ResourceType.FOOD, 250);
        }

    }
}
