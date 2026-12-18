package com.blitzdefence.economy;


public interface Produceable {
    // pre-conditions: given a created farm and bank
    // post-conditions: either produce or don't produce, based on resource counts
    public void produce(ResourceBank bank);

    // pre-condition: given a created farm and bank
    // post-conditions: either upgrade or don't upgrade, based on gold counts
    public void plantEfficiencyLevel(ResourceBank bank);
}
