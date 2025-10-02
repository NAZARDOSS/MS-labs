package allTasks.common;

// крок 0 - КРОК 0. Мінімальна підготовка

// клас, який видає числа 
// 𝑈(0,1) з фіксованим seed.

// Seed — це просто ціле число, яким ми ініціалізуємо внутрішній стан генератора Random.

// Далі генератор працює детерміновано: один і той самий seed ⇒ та сама послідовність чисел; інший seed ⇒ інша послідовність.

import java.util.Random;

public class UniformBase {
    private final Random rng;

    public UniformBase(long seed) {
        this.rng = new Random(seed);
    }

    public double uniform01() {
        return rng.nextDouble();
    }

    public static void main(String[] args) {
        UniformBase gen = new UniformBase(123L); 
        for (int i = 0; i < 5; i++) {
            System.out.printf("%.6f%n", gen.uniform01());
        }
    }
}

