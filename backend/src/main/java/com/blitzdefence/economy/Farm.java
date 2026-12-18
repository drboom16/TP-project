package com.blitzdefence.economy;

import com.blitzdefence.config.GameConfig;
import com.blitzdefence.domain.ResourceType;


public class Farm {
    private int plantEfficiencyLevel;
    GameConfig.BuildingSpec theSpec;
    private long moneySpent;


    public Farm(int theCost, String id, ResourceType theType, String name) {
        this.theSpec = new GameConfig.BuildingSpec(id, name, theType, 1000, theCost, 25);
        this.plantEfficiencyLevel = 1;
        this.moneySpent = theCost;
    }

    public void produce(ResourceBank bank, ResourceType theType) {
        try {
            bank.spend(new Cost(0, 0, 0,theSpec.upkeepFood()));
            bank.add(theType, theSpec.producesPerTurn());

        } catch (ResourceBank.InsufficientResourcesException e) {
            System.out.println("Not enough food");
        }
    }

    public void plantEfficiencyLevel(ResourceBank bank) {
        if (plantEfficiencyLevel < 5) {
            try {
                bank.spend(new Cost((long) (moneySpent*0.3), 0, 0, 0));
                theSpec = new GameConfig.BuildingSpec(theSpec.id(), theSpec.name(), theSpec.produces(), EconomyService.effectiveOutput(theSpec, plantEfficiencyLevel), theSpec.costGold(), (int) (EconomyService.effectiveUpkeepFood(theSpec, plantEfficiencyLevel)));
                plantEfficiencyLevel = plantEfficiencyLevel + 1;
                moneySpent = (long) (moneySpent + moneySpent*0.3);
                
            } catch (ResourceBank.InsufficientResourcesException e) {
                System.out.println("Not enough gold");
            }
        }
        
    }

    public long getProduces() {
        return this.theSpec.producesPerTurn();
    }
}
