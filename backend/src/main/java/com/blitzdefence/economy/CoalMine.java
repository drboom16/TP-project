package com.blitzdefence.economy;

import com.blitzdefence.domain.ResourceType;

public class CoalMine implements Produceable {
    public void produce(ResourceBank bank) {
        try {
            bank.spend(new Cost(0, 0, 0, 25));
            bank.add(ResourceType.COAL, 1000);

        } catch (ResourceBank.InsufficientResourcesException e) {
            System.out.println("Not enough food");
        }

    }

    
}
