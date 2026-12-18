package com.blitzdefence.economy;

import com.blitzdefence.domain.ResourceType;

public class CoalMine implements Produceable {
    private Farm theFarm;

    public CoalMine() {
        this.theFarm = new Farm(100, "coal_mine", ResourceType.COAL, "Coal mine");
    }

    public void produce(ResourceBank bank) {
        theFarm.produce(bank, ResourceType.COAL);
    }

    public void plantEfficiencyLevel(ResourceBank bank) {
        theFarm.plantEfficiencyLevel(bank);
    }
    
}
