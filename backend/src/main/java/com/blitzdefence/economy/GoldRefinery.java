package com.blitzdefence.economy;

import com.blitzdefence.domain.ResourceType;

public class GoldRefinery implements Produceable {
    private Farm theFarm;

    public GoldRefinery() {
        this.theFarm = new Farm(300, "gold_refinery", ResourceType.GOLD, "Gold refinery");
    }

    public void produce(ResourceBank bank) {
        theFarm.produce(bank, ResourceType.GOLD);
    }

    public void plantEfficiencyLevel(ResourceBank bank) {
        theFarm.plantEfficiencyLevel(bank);
    }
    
}
