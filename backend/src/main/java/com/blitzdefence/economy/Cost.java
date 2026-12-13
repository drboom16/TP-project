package com.blitzdefence.economy;

/**
 * An immutable amount of the four resources — a build cost, a refund or an upkeep bill.
 *
 * <p>DONE — includes small factories for the common single-resource cases and arithmetic
 * helpers the trainees' economy code will need.</p>
 */
public record Cost(long gold, long steel, long coal, long food) {

    public static final Cost ZERO = new Cost(0, 0, 0, 0);

    public static Cost gold(long amount)  { return new Cost(amount, 0, 0, 0); }
    public static Cost steel(long amount) { return new Cost(0, amount, 0, 0); }
    public static Cost coal(long amount)  { return new Cost(0, 0, amount, 0); }
    public static Cost food(long amount)  { return new Cost(0, 0, 0, amount); }

    /** Scale every component by a fraction and floor it — used for refunds (e.g. 0.5 scrap). */
    public Cost scaled(double fraction) {
        return new Cost(
                (long) Math.floor(gold * fraction),
                (long) Math.floor(steel * fraction),
                (long) Math.floor(coal * fraction),
                (long) Math.floor(food * fraction));
    }

    public Cost plus(Cost other) {
        return new Cost(
                gold + other.gold,
                steel + other.steel,
                coal + other.coal,
                food + other.food);
    }
}
