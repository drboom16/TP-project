package com.blitzdefence.combat;

import com.blitzdefence.economy.Cost;
import com.blitzdefence.economy.ResourceBank;

public class StandardGun implements Upkeepable {
    public boolean upKeep(ResourceBank bank) {
        try {
            bank.spend(new Cost(0, 0, 100, 0));
        }  catch (ResourceBank.InsufficientResourcesException e) {
            return false;
        }
        return true;
    }


}