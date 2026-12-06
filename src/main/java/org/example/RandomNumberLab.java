package org.example;

import java.util.Locale;
import java.util.Scanner;

/** Генерация выборки и вывод результатов лабораторной работы. */
public final class RandomNumberLab {
    private RandomNumberLab() { }

    public static void run(Scanner in) {
        System.out.print("Размер выборки N (4..1000000, рекомендуется 10000) = ");
        int n = in.nextInt();
        System.out.print("Начальное состояние seed (0..4294967295) = ");
        long seed = in.nextLong();
        report(n, seed);
    }

    /** Без аргументов: воспроизводимый пример N=10000, seed=1; иначе: N seed. */
    public static void main(String[] args) {
        try {
            if (args.length != 0 && args.length != 2) {
                throw new IllegalArgumentException("Использование: RandomNumberLab [N seed]");
            }
            report(args.length == 0 ? 10000 : Integer.parseInt(args[0]),
                    args.length == 0 ? 1 : Long.parseLong(args[1]));
        } catch (IllegalArgumentException e) {
            System.err.println("Ошибка: " + e.getMessage());
            System.exit(1);
        }
    }

    public static void report(int n, long seed) {
        if (n < 4 || n > 1_000_000) {
            throw new IllegalArgumentException("Размер выборки должен быть от 4 до 1000000");
        }
        var generator = new LinearCongruentialGenerator(seed);
        long[] values = new long[n];
        for (int i = 0; i < n; i++) values[i] = generator.nextLong();
        var s = RandomStatistics.summarize(values);
        var test = RandomStatistics.monobit(values, 0.01);
        System.out.println("\nЛинейный конгруэнтный генератор");
        System.out.println("x[n+1] = (1664525*x[n] + 1013904223) mod 2^32; u = x/2^32");
        System.out.printf("N = %d, seed = %d, период T = 4294967296%n", n, seed);
        if (n > 65536) System.out.println("Размер выборки превышает ориентир sqrt(T) = 65536 со слайда.");
        System.out.print("Первые числа: ");
        for (int i = 0; i < Math.min(n, 10); i++) System.out.print(values[i] + " ");
        System.out.println();
        System.out.println("Статистика u на [0, 1):");
        System.out.printf(Locale.ROOT,
                "Минимум = %.8f; максимум = %.8f%nСреднее = %.8f (ориентир 0.5)%n"
                + "Дисперсия (делитель N) = %.8f (ориентир 1/12 = %.8f)%n"
                + "Исправленная дисперсия (N-1) = %.8f%nСтандартное отклонение = %.8f%n"
                + "Корреляция соседних значений = %.8f (ориентир 0; NaN — не определена)%n",
                s.minimum(), s.maximum(), s.mean(), s.variance(), 1.0 / 12,
                s.unbiasedVariance(), s.standardDeviation(), s.lagOneCorrelation());
        System.out.println("Гистограмма (10 равных интервалов, ожидается примерно N/10):");
        int[] bins = new int[10];
        for (long value : values) bins[(int) (value * 10 / LinearCongruentialGenerator.MODULUS)]++;
        for (int i = 0; i < bins.length; i++) {
            System.out.printf(Locale.ROOT, "[%.1f; %.1f): %d%n", i / 10.0, (i + 1) / 10.0, bins[i]);
        }
        System.out.printf(Locale.ROOT,
                "Частотный побитовый тест (все 32 бита каждого числа):%n"
                + "Битов = %d; нулей = %d; единиц = %d; доля единиц = %.8f%n"
                + "S_obs = %.8f; p-value = %.8f; alpha = %.2f%n%s%n",
                test.bitCount(), test.zeros(), test.ones(), test.ones() / (double) test.bitCount(),
                test.statistic(), test.pValue(), test.alpha(),
                test.passed() ? "Тест пройден: гипотеза о равных долях битов не отвергается."
                        : "Тест не пройден: гипотеза о равных долях битов отвергается.");
        System.out.println("ЛКГ предсказуем и не пригоден для криптографии. Один тест не доказывает случайность.");
    }
}
