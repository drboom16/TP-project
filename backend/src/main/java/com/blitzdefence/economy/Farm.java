package com.blitzdefence.economy;

import com.blitzdefence.domain.ResourceType;
import java.util.List;

public class Farm {
    private long theUpKeep;
    private long produces;
    private int plantEfficiencyLevel;
    private long moneySpent;


    public Farm(long theCost) {
        this.theUpKeep = 25;
        this.produces = 1000;
        this.plantEfficiencyLevel = 1;
        this.moneySpent = theCost;
    }

    public void produce(ResourceBank bank, ResourceType theType) {
        try {
            bank.spend(new Cost(0, 0, 0, theUpKeep));
            bank.add(theType, produces);

        } catch (ResourceBank.InsufficientResourcesException e) {
            System.out.println("Not enough food");
        }
    }

    public void plantEfficiencyLevel(ResourceBank bank, PlacedBuilding theBuilding, BuildingStore theMap, Produceable theFarm) {
        if (plantEfficiencyLevel < 5) {
            try {
                bank.spend(new Cost((long) (moneySpent*0.3), 0, 0, theUpKeep));
                produces = (long) (produces * 1.25);
                theUpKeep = (long) (theUpKeep * 1.15);
                plantEfficiencyLevel = plantEfficiencyLevel + 1;
                moneySpent = (long) (moneySpent + moneySpent*0.3);
                List<PlacedBuilding> theList = theMap.get(theBuilding.session());
                theList.remove(theBuilding);
                theList.add(new PlacedBuilding(theBuilding.buildingId(), plantEfficiencyLevel, moneySpent, theFarm, theBuilding.session()));
            } catch (ResourceBank.InsufficientResourcesException e) {
                System.out.println("Not enough gold");
            }
        }
        
    }

    public long getProduces() {
        return this.produces;
    }


    
}
