package com.blitzdefence.economy;

import com.blitzdefence.domain.ResourceType;

public class SteelMill implements Produceable {
    private Farm theFarm;

    public SteelMill() {
        this.theFarm = new Farm(300, "steel_mill", ResourceType.STEEL, "Steel mill");
    }

    public void produce(ResourceBank bank) {
        theFarm.produce(bank, ResourceType.STEEL);
    }

    public void plantEfficiencyLevel(ResourceBank bank) {
        theFarm.plantEfficiencyLevel(bank);
    }
}
