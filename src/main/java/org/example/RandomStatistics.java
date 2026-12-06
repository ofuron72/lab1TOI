package org.example;

/** Статистика нормированных значений u=x/2^32 и частотный тест исходных битов. */
public final class RandomStatistics {
    private RandomStatistics() { }

    public record Summary(int count, double minimum, double maximum, double mean,
                          double variance, double unbiasedVariance, double standardDeviation,
                          double lagOneCorrelation) { }

    public record Monobit(long bitCount, long zeros, long ones, double statistic,
                          double pValue, double alpha) {
        public boolean passed() { return pValue >= alpha; }
    }

    public static Summary summarize(long[] values) {
        validate(values);
        if (values.length < 2) {
            throw new IllegalArgumentException("Для статистики нужны минимум два числа");
        }
        double mean = 0, m2 = 0, min = 1, max = 0;
        int n = 0;
        for (long value : values) {
            double u = value / (double) LinearCongruentialGenerator.MODULUS;
            double delta = u - mean;
            mean += delta / ++n;
            m2 += delta * (u - mean); // Устойчивый алгоритм Уэлфорда.
            min = Math.min(min, u);
            max = Math.max(max, u);
        }
        // Корреляция Пирсона между (u[0],...,u[n-2]) и (u[1],...,u[n-1]).
        double leftMean = 0, rightMean = 0;
        for (int i = 0; i < n - 1; i++) {
            leftMean += values[i] / (double) LinearCongruentialGenerator.MODULUS;
            rightMean += values[i + 1] / (double) LinearCongruentialGenerator.MODULUS;
        }
        leftMean /= n - 1;
        rightMean /= n - 1;
        double covariance = 0, leftSquares = 0, rightSquares = 0;
        for (int i = 0; i < n - 1; i++) {
            double a = values[i] / (double) LinearCongruentialGenerator.MODULUS - leftMean;
            double b = values[i + 1] / (double) LinearCongruentialGenerator.MODULUS - rightMean;
            covariance += a * b;
            leftSquares += a * a;
            rightSquares += b * b;
        }
        double correlation = leftSquares == 0 || rightSquares == 0 ? Double.NaN
                : covariance / Math.sqrt(leftSquares * rightSquares);
        return new Summary(n, min, max, mean, m2 / n, m2 / (n - 1),
                Math.sqrt(m2 / n), correlation);
    }

    /** NIST SP 800-22, 2.1: все 32 бита каждого числа, включая ведущие нули. */
    public static Monobit monobit(long[] values, double alpha) {
        validate(values);
        if (!Double.isFinite(alpha) || alpha <= 0 || alpha >= 1) {
            throw new IllegalArgumentException("Уровень значимости должен быть между 0 и 1");
        }
        long bits = 32L * values.length;
        if (bits < 100) {
            throw new IllegalArgumentException("Для теста нужны минимум 100 бит (4 числа)");
        }
        long ones = 0;
        for (long value : values) {
            ones += Long.bitCount(value);
        }
        double statistic = Math.abs(2 * ones - bits) / Math.sqrt(bits);
        return new Monobit(bits, bits - ones, ones, statistic,
                erfc(statistic / Math.sqrt(2)), alpha);
    }

    /** Приближение erfc для z>=0, абсолютная погрешность порядка 1.5e-7. */
    private static double erfc(double z) {
        if (z == 0) return 1;
        double t = 1 / (1 + 0.3275911 * z);
        double polynomial = (((((1.061405429 * t - 1.453152027) * t)
                + 1.421413741) * t - 0.284496736) * t + 0.254829592) * t;
        return Math.max(0, Math.min(1, polynomial * Math.exp(-z * z)));
    }

    private static void validate(long[] values) {
        if (values == null || values.length == 0) {
            throw new IllegalArgumentException("Выборка не должна быть пустой");
        }
        for (long value : values) {
            if (value < 0 || value >= LinearCongruentialGenerator.MODULUS) {
                throw new IllegalArgumentException("Значения должны быть беззнаковыми 32-битными числами");
            }
        }
    }
}
