package org.example;

/** Учебный ЛКГ: x[n+1] = (1664525*x[n] + 1013904223) mod 2^32. */
public final class LinearCongruentialGenerator {
    public static final long MODULUS = 1L << 32;
    private static final long MASK = MODULUS - 1;
    private static final long MULTIPLIER = 1664525;
    private static final long INCREMENT = 1013904223;
    private long state;

    public LinearCongruentialGenerator(long seed) {
        if (seed < 0 || seed >= MODULUS) {
            throw new IllegalArgumentException("Seed должен быть от 0 до 4294967295");
        }
        state = seed;
    }

    /** Возвращает очередное беззнаковое 32-битное число в long; seed не выдаётся. */
    public long nextLong() {
        state = (MULTIPLIER * state + INCREMENT) & MASK;
        return state;
    }

    /** Пропускает steps состояний за O(log steps), возводя аффинное преобразование в степень. */
    public void skip(long steps) {
        if (steps < 0) {
            throw new IllegalArgumentException("Число пропусков должно быть неотрицательным");
        }
        long a = MULTIPLIER, c = INCREMENT;
        while (steps != 0) {
            if ((steps & 1) != 0) {
                state = (a * state + c) & MASK;
            }
            c = ((a + 1) * c) & MASK;
            a = (a * a) & MASK;
            steps >>>= 1;
        }
        // Переполнение long сохраняет младшие 32 бита, т.е. результат по модулю 2^32.
    }
}
