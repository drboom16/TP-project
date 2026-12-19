package com.blitzdefence.combat;

import com.blitzdefence.config.GameConfig;
import com.blitzdefence.economy.Cost;
import com.blitzdefence.economy.ResourceBank;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.within;
import static org.mockito.Mockito.clearInvocations;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;

/** Tests gun combat behaviour, upgrades and upgrade expenditure. */
class GunTest {

    private final ResourceBank bank = mock(ResourceBank.class);

    // Standard QF 3.7-inch: 10 damage, 3s reload, range 4, placed at tile 0.
    private Gun standardGun() {
        return new Gun(GameConfig.defaults().guns().get(1), 0.0);
    }

    private GameConfig.UpgradeSpec crewTraining() {
        return GameConfig.defaults().upgrades().crewTraining();
    }

    private GameConfig.UpgradeSpec improvedMunitions() {
        return GameConfig.defaults().upgrades().improvedMunitions();
    }

    @Test
    void firingAppliesDamageAndStartsReload() {
        Gun gun = standardGun();
        Bomber bomber = new Bomber("light", 20, 5, 0.75);

        boolean destroyed = gun.fireAt(bomber);

        assertThat(destroyed).isFalse();
        assertThat(bomber.hp()).isEqualTo(10);
        assertThat(gun.isReady()).isFalse();
    }

    @Test
    void cannotFireWhileReloadingUntilEnoughTimePasses() {
        Gun gun = standardGun();
        Bomber bomber = new Bomber("standard", 40, 10, 1.0);

        gun.fireAt(bomber);
        assertThatThrownBy(() -> gun.fireAt(bomber)).isInstanceOf(IllegalStateException.class);

        gun.tick(2.0);
        assertThat(gun.isReady()).isFalse();
        gun.tick(1.0);
        assertThat(gun.isReady()).isTrue();
        assertThat(gun.fireAt(bomber)).isFalse();
        assertThat(bomber.hp()).isEqualTo(20);
    }

    @Test
    void outOfRangeTargetsCannotBeHit() {
        Gun gun = standardGun();
        Bomber far = new Bomber("light", 20, 5, 0.75);
        far.advance(10.0);

        assertThat(gun.inRange(far)).isFalse();
        assertThatThrownBy(() -> gun.fireAt(far)).isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void targetingPicksTheBomberFurthestAlongTheCorridor() {
        Gun gun = standardGun();
        Bomber near = new Bomber("light", 20, 5, 0.75);
        Bomber mid = new Bomber("light", 20, 5, 0.75);
        mid.advance(2.0);
        Bomber outOfRange = new Bomber("light", 20, 5, 0.75);
        outOfRange.advance(9.0);

        assertThat(gun.pickTarget(List.of(near, mid, outOfRange))).contains(mid);
    }

    @Test
    void destroyedBombersAreNotTargeted() {
        Gun gun = standardGun();
        Bomber dead = new Bomber("light", 20, 5, 0.75);
        dead.takeDamage(20);

        assertThat(gun.pickTarget(List.of(dead))).isEmpty();
    }

    // Upgrade tests

    @Test
    void newGunHasNoUpgrades() {
        Gun gun = standardGun();

        assertThat(gun.getUpgradeLevel(crewTraining().id())).isZero();
        assertThat(gun.getUpgradeLevel(improvedMunitions().id())).isZero();
        assertThat(gun.totalCost()).isEqualTo(750);
        assertThat(gun.upkeep()).isEqualTo(100);
    }

    @Test
    void crewTrainingReducesReloadTime() {
        Gun gun = standardGun();

        assertThat(gun.upgrade(bank, crewTraining())).isTrue();

        assertThat(gun.reloadSeconds()).isCloseTo(2.55, within(1e-9));
        assertThat(gun.damage()).isEqualTo(10);
        assertThat(gun.rangeTiles()).isEqualTo(4);
        assertThat(gun.getUpgradeLevel(crewTraining().id())).isEqualTo(1);
    }

    @Test
    void improvedMunitionsIncreasesDamage() {
        Gun gun = standardGun();

        assertThat(gun.upgrade(bank, improvedMunitions())).isTrue();

        assertThat(gun.damage()).isEqualTo(12);
        assertThat(gun.reloadSeconds()).isEqualTo(3.0);
        assertThat(gun.rangeTiles()).isEqualTo(4);
        assertThat(gun.getUpgradeLevel(improvedMunitions().id())).isEqualTo(1);
    }

    @Test
    void successiveCrewTrainingUpgradesCompound() {
        Gun gun = standardGun();

        gun.upgrade(bank, crewTraining());
        gun.upgrade(bank, crewTraining());

        assertThat(gun.reloadSeconds()).isCloseTo(2.1675, within(1e-9));
        assertThat(gun.getUpgradeLevel(crewTraining().id())).isEqualTo(2);
    }

    @Test
    void successiveMunitionsUpgradesCompound() {
        Gun gun = standardGun();

        gun.upgrade(bank, improvedMunitions());
        gun.upgrade(bank, improvedMunitions());

        assertThat(gun.damage()).isEqualTo(14);
        assertThat(gun.getUpgradeLevel(improvedMunitions().id())).isEqualTo(2);
    }

    @Test
    void upgradeTracksAreIndependent() {
        Gun gun = standardGun();

        gun.upgrade(bank, crewTraining());
        gun.upgrade(bank, crewTraining());
        gun.upgrade(bank, improvedMunitions());

        assertThat(gun.getUpgradeLevel(crewTraining().id())).isEqualTo(2);
        assertThat(gun.getUpgradeLevel(improvedMunitions().id())).isEqualTo(1);
        assertThat(gun.reloadSeconds()).isCloseTo(2.1675, within(1e-9));
        assertThat(gun.damage()).isEqualTo(12);
    }

    @Test
    void crewTrainingCannotExceedMaximumLevel() throws Exception {
        Gun gun = standardGun();

        gun.upgrade(bank, crewTraining());
        gun.upgrade(bank, crewTraining());
        gun.upgrade(bank, crewTraining());
        clearInvocations(bank);

        assertThatThrownBy(() -> gun.upgrade(bank, crewTraining()))
                .isInstanceOf(IllegalStateException.class);

        assertThat(gun.getUpgradeLevel(crewTraining().id())).isEqualTo(3);
        assertThat(gun.reloadSeconds()).isCloseTo(1.842375, within(1e-9));
        assertThat(gun.totalCost()).isEqualTo(2058);
        verifyNoInteractions(bank);
    }

    @Test
    void improvedMunitionsCannotExceedMaximumLevel() throws Exception {
        Gun gun = standardGun();

        gun.upgrade(bank, improvedMunitions());
        gun.upgrade(bank, improvedMunitions());
        clearInvocations(bank);

        assertThatThrownBy(() -> gun.upgrade(bank, improvedMunitions()))
                .isInstanceOf(IllegalStateException.class);

        assertThat(gun.getUpgradeLevel(improvedMunitions().id())).isEqualTo(2);
        assertThat(gun.damage()).isEqualTo(14);
        assertThat(gun.totalCost()).isEqualTo(1470);
        verifyNoInteractions(bank);
    }

    @Test
    void maximumUpgradeLevelDoesNotPreventOtherUpgrades() {
        Gun gun = standardGun();

        gun.upgrade(bank, improvedMunitions());
        gun.upgrade(bank, improvedMunitions());
        assertThat(gun.upgrade(bank, crewTraining())).isTrue();

        assertThat(gun.getUpgradeLevel(improvedMunitions().id())).isEqualTo(2);
        assertThat(gun.getUpgradeLevel(crewTraining().id())).isEqualTo(1);
        assertThat(gun.reloadSeconds()).isCloseTo(2.55, within(1e-9));
    }

    @Test
    void upgradingOneGunDoesNotAffectAnother() {
        Gun first = standardGun();
        Gun second = standardGun();

        first.upgrade(bank, improvedMunitions());
        first.upgrade(bank, crewTraining());

        assertThat(second.damage()).isEqualTo(10);
        assertThat(second.reloadSeconds()).isEqualTo(3.0);
        assertThat(second.getUpgradeLevel(improvedMunitions().id())).isZero();
        assertThat(second.getUpgradeLevel(crewTraining().id())).isZero();
        assertThat(second.totalCost()).isEqualTo(750);
        assertThat(second.upkeep()).isEqualTo(100);
    }

    @Test
    void firingAppliesUpgradedDamage() {
        Gun gun = standardGun();
        Bomber bomber = new Bomber("light", 20, 5, 0.75);

        gun.upgrade(bank, improvedMunitions());

        assertThat(gun.fireAt(bomber)).isFalse();
        assertThat(bomber.hp()).isEqualTo(8);
    }

    @Test
    void firingUsesUpgradedReloadTime() {
        Gun gun = standardGun();
        Bomber bomber = new Bomber("standard", 40, 10, 1.0);

        gun.upgrade(bank, crewTraining());
        gun.fireAt(bomber);

        assertThat(gun.cooldownRemaining()).isCloseTo(2.55, within(1e-9));
        gun.tick(2.5);
        assertThat(gun.isReady()).isFalse();
        gun.tick(0.1);
        assertThat(gun.isReady()).isTrue();
    }

    @Test
    void plantEfficiencyCannotBeAppliedToGun() {
        Gun gun = standardGun();
        GameConfig.UpgradeSpec spec = GameConfig.defaults().upgrades().plantEfficiency();

        assertThatThrownBy(() -> gun.upgrade(bank, spec))
                .isInstanceOf(IllegalArgumentException.class);

        assertThat(gun.getUpgradeLevel(spec.id())).isZero();
        assertThat(gun.damage()).isEqualTo(10);
        assertThat(gun.reloadSeconds()).isEqualTo(3.0);
        assertThat(gun.upkeep()).isEqualTo(100);
        assertThat(gun.totalCost()).isEqualTo(750);
        verifyNoInteractions(bank);
    }

    @Test
    void upgradeChargesCorrectSteelCost() throws Exception {
        Gun gun = standardGun();

        assertThat(gun.upgrade(bank, crewTraining())).isTrue();

        verify(bank).spend(new Cost(0, 300, 0, 0));
        assertThat(gun.totalCost()).isEqualTo(1050);
    }

    @Test
    void successiveUpgradeCostsIncludePreviousExpenditure() throws Exception {
        Gun gun = standardGun();
        var order = inOrder(bank);

        gun.upgrade(bank, crewTraining());
        gun.upgrade(bank, improvedMunitions());
        gun.upgrade(bank, crewTraining());
        gun.upgrade(bank, improvedMunitions());
        gun.upgrade(bank, crewTraining());

        order.verify(bank).spend(new Cost(0, 300, 0, 0));
        order.verify(bank).spend(new Cost(0, 420, 0, 0));
        order.verify(bank).spend(new Cost(0, 588, 0, 0));
        order.verify(bank).spend(new Cost(0, 823, 0, 0));
        order.verify(bank).spend(new Cost(0, 1152, 0, 0));
        order.verifyNoMoreInteractions();
        assertThat(gun.totalCost()).isEqualTo(4033);
    }

    @Test
    void insufficientSteelPreventsUpgrade() throws Exception {
        Gun gun = standardGun();
        doThrow(ResourceBank.InsufficientResourcesException.class)
                .when(bank).spend(new Cost(0, 300, 0, 0));

        assertThat(gun.upgrade(bank, improvedMunitions())).isFalse();

        assertThat(gun.damage()).isEqualTo(10);
        assertThat(gun.reloadSeconds()).isEqualTo(3.0);
        assertThat(gun.upkeep()).isEqualTo(100);
        assertThat(gun.totalCost()).isEqualTo(750);
        assertThat(gun.getUpgradeLevel(improvedMunitions().id())).isZero();
        verify(bank).spend(new Cost(0, 300, 0, 0));
    }

    @Test
    void gunUpgradesDoNotChangeUpkeep() throws Exception {
        Gun gun = standardGun();

        gun.upgrade(bank, crewTraining());
        gun.upgrade(bank, improvedMunitions());

        assertThat(gun.upkeep()).isEqualTo(100);
        assertThat(gun.upKeep(bank)).isTrue();
        verify(bank).spend(new Cost(0, 0, 100, 0));
    }
}
