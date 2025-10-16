package allTasks.common;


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

