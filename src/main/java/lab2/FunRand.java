package lab2;

import java.util.concurrent.ThreadLocalRandom;

final class FunRand {
    static double exp(double mean) {
        double u = 1.0 - ThreadLocalRandom.current().nextDouble(); // U ∈ (0,1]
        return -mean * Math.log(u);
    }
}