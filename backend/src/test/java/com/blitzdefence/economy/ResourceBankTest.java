package com.blitzdefence.economy;

import com.blitzdefence.config.GameConfig;
import com.blitzdefence.domain.ResourceType;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * DONE — a complete example test for the resource maths.
 */
class ResourceBankTest {

    @Test
    void startingStockMatchesConfig() {
        ResourceBank bank = ResourceBank.startingStock(GameConfig.defaults());
        assertThat(bank.gold()).isEqualTo(1_000);
        assertThat(bank.steel()).isEqualTo(2_000);
        assertThat(bank.coal()).isEqualTo(1_000);
        assertThat(bank.food()).isEqualTo(500);
    }

    @Test
    void canAffordChecksEveryResource() {
        ResourceBank bank = new ResourceBank(100, 100, 100, 100);
        assertThat(bank.canAfford(new Cost(100, 100, 100, 100))).isTrue();
        assertThat(bank.canAfford(new Cost(101, 0, 0, 0))).isFalse();
        assertThat(bank.canAfford(Cost.steel(101))).isFalse();
    }

    @Test
    void spendDeductsAllResources() {
        ResourceBank bank = new ResourceBank(500, 500, 500, 500);
        bank.spend(new Cost(100, 200, 300, 400));
        assertThat(bank.snapshot()).isEqualTo(new Cost(400, 300, 200, 100));
    }

    @Test
    void spendOverBalanceThrowsAndChangesNothing() {
        ResourceBank bank = new ResourceBank(50, 50, 50, 50);
        assertThatThrownBy(() -> bank.spend(Cost.gold(51)))
                .isInstanceOf(ResourceBank.InsufficientResourcesException.class);
        // Balances untouched.
        assertThat(bank.snapshot()).isEqualTo(new Cost(50, 50, 50, 50));
    }

    @Test
    void addCreditsResources() {
        ResourceBank bank = new ResourceBank(0, 0, 0, 0);
        bank.add(ResourceType.STEEL, 750);
        bank.add(Cost.gold(500));
        assertThat(bank.steel()).isEqualTo(750);
        assertThat(bank.gold()).isEqualTo(500);
    }

    @Test
    void scaledFloorsRefunds() {
        // 50% scrap refund of a 750-steel gun => 375 steel.
        assertThat(Cost.steel(750).scaled(0.5)).isEqualTo(Cost.steel(375));
        // Floors odd amounts: 50% of 25 => 12.
        assertThat(Cost.coal(25).scaled(0.5)).isEqualTo(Cost.coal(12));
    }
}
