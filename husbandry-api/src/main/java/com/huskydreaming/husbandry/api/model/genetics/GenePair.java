package com.huskydreaming.husbandry.api.model.genetics;

/**
 * The two copies of one trait's gene, one inherited from each parent. Each copy is a grade from 1 to 5.
 *
 * <p>Players never see the copies, only {@link #grade()}. Keeping both lets a strong gene hide behind a weak one and
 * turn up again in the next generation.
 */
public record GenePair(int first, int second) {

    public static final int MIN_GRADE = 1;
    public static final int MAX_GRADE = 5;

    public GenePair {
        requireGrade(first, "first");
        requireGrade(second, "second");
    }

    public static GenePair of(int first, int second) {
        return new GenePair(first, second);
    }

    /** The grade players see: the average of both copies, rounded up. */
    public int grade() {
        return (first + second + 1) / 2;
    }

    private static void requireGrade(int grade, String copy) {
        if (grade < MIN_GRADE || grade > MAX_GRADE) {
            throw new IllegalArgumentException(
                    "The " + copy + " copy must be a grade from " + MIN_GRADE + " to " + MAX_GRADE + ", but was " + grade);
        }
    }
}
