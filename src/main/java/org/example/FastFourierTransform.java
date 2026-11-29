package org.example;

import java.util.Locale;
import java.util.NoSuchElementException;
import java.util.Scanner;

/** БПФ Кули — Тьюки по основанию 2. Число отсчётов должно быть степенью двойки. */
public final class FastFourierTransform {
    private FastFourierTransform() {
    }

    /** Комплексное число: real + imaginary * i. */
    public record Complex(double real, double imaginary) {
        public Complex add(Complex other) {
            return new Complex(real + other.real, imaginary + other.imaginary);
        }

        public Complex subtract(Complex other) {
            return new Complex(real - other.real, imaginary - other.imaginary);
        }

        public Complex multiply(Complex other) {
            return new Complex(real * other.real - imaginary * other.imaginary,
                    real * other.imaginary + imaginary * other.real);
        }
    }

    /**
     * Вычисляет X[k] = сумма x[j] * exp(-2*pi*i*j*k/N).
     * Возвращает новый массив, исходные данные не изменяет.
     * Время O(N log N), дополнительная память O(N).
     */
    public static Complex[] fft(Complex[] input) {
        return transform(input, false);
    }

    /** Обратное БПФ: положительный знак в экспоненте и деление на N. */
    public static Complex[] ifft(Complex[] input) {
        return transform(input, true);
    }

    private static void validateSize(int n) {
        if (n <= 0 || (n & (n - 1)) != 0) {
            throw new IllegalArgumentException("Количество отсчётов должно быть степенью двойки: 1, 2, 4, 8, ...");
        }
    }

    private static Complex[] transform(Complex[] input, boolean inverse) {
        if (input == null) {
            throw new IllegalArgumentException("Массив отсчётов не задан");
        }
        int n = input.length;
        validateSize(n);
        for (Complex value : input) {
            if (value == null || !Double.isFinite(value.real) || !Double.isFinite(value.imaginary)) {
                throw new IllegalArgumentException("Отсчёты должны содержать конечные действительные и мнимые части");
            }
        }
        Complex[] values = input.clone();

        // Перестановка индексов в порядке обращения их двоичных разрядов.
        for (int i = 1, j = 0; i < n; i++) {
            int bit = n >> 1;
            while ((j & bit) != 0) {
                j ^= bit;
                bit >>= 1;
            }
            j ^= bit;
            if (i < j) {
                Complex temporary = values[i];
                values[i] = values[j];
                values[j] = temporary;
            }
        }

        // Объединение преобразований блоков длиной 2, 4, 8, ... операцией «бабочка».
        for (int length = 2; length <= n; ) {
            int half = length / 2;
            double angle = (inverse ? 2 : -2) * Math.PI / length;
            for (int j = 0; j < half; j++) {
                Complex factor = new Complex(Math.cos(angle * j), Math.sin(angle * j));
                for (int start = 0; start < n; start += length) {
                    Complex even = values[start + j];
                    Complex odd = values[start + j + half].multiply(factor);
                    values[start + j] = even.add(odd);
                    values[start + j + half] = even.subtract(odd);
                }
            }
            if (length == n) {
                break; // Не допускаем переполнения length при следующем удвоении.
            }
            length *= 2;
        }
        if (inverse) {
            for (int i = 0; i < n; i++) {
                values[i] = new Complex(values[i].real / n, values[i].imaginary / n);
            }
        }
        return values;
    }

    /** Самостоятельный запуск: N, затем N пар действительной и мнимой частей. */
    public static void main(String[] args) {
        try (Scanner in = new Scanner(System.in).useLocale(Locale.US)) {
            System.out.print("Количество отсчётов N (степень двойки): ");
            int n = in.nextInt();
            validateSize(n);
            Complex[] input = new Complex[n];
            System.out.println("Введите для каждого отсчёта действительную и мнимую части через пробел.");
            System.out.println("Для вещественного сигнала мнимая часть равна 0. Дробные числа вводите через точку.");
            for (int i = 0; i < n; i++) {
                System.out.printf("x[%d]: ", i);
                input[i] = new Complex(in.nextDouble(), in.nextDouble());
            }
            Complex[] spectrum = fft(input);
            print("Результат прямого БПФ", "X", spectrum);
            print("Восстановленные отсчёты после обратного БПФ", "x", ifft(spectrum));
        } catch (NoSuchElementException e) {
            System.out.println("Ошибка: введите целое N и N пар чисел");
        } catch (IllegalArgumentException e) {
            System.out.println("Ошибка: " + e.getMessage());
        }
    }

    private static void print(String title, String label, Complex[] values) {
        System.out.println(title + ":");
        for (int i = 0; i < values.length; i++) {
            System.out.printf(Locale.US, "%s[%d] = %.6f %+.6fi%n",
                    label, i, values[i].real, values[i].imaginary);
        }
    }
}
