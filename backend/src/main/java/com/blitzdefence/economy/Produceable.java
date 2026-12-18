package com.blitzdefence.economy;


public interface Produceable {
    // pre-conditions: given a created farm
    // post-conditions: either produce or don't produce, based on resource counts
    public void produce(ResourceBank bank);
}
