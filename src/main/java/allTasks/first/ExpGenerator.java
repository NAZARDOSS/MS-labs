package allTasks.first;

import allTasks.common.UniformBase;
import allTasks.common.HistogramImage;

public class ExpGenerator {
    private final UniformBase base;

    public ExpGenerator(long seed) {
        this.base = new UniformBase(seed); // базове U(0,1)
    }

    // x = -(1/λ) ln U, U~U(0,1)
    public double exp(double lambda) {
        double u = base.uniform01();
        if (u <= 0.0)
            u = Double.MIN_VALUE; // захист від log(0)
        return -Math.log(u) / lambda;
    }

    // вибірка з n значень лямбди
    public double[] sample(int n, double lambda) {
        double[] a = new double[n];
        for (int i = 0; i < n; i++)
            a[i] = exp(lambda);
        return a;
    }

    public static double mean(double[] data) {
        double s = 0.0;
        for (double x : data)
            s += x;
        return s / data.length;
    }

    public static double variance(double[] data) {
        double mu = mean(data);
        double s2 = 0.0;
        for (double x : data) {
            double d = x - mu;
            s2 += d * d;
        }
        return s2 / (data.length - 1); // незміщена оцінка
    }

    public static void main(String[] args) throws Exception {
        int n = 1000;
        int m = 20; // ~20 інтервалів
        long seed = 123L;
        double[] lambdas = { 0.5 };

        for (double lambda : lambdas) {
            System.out.println("\n===============================");
            System.out.printf("Exp(λ=%.3f), n=%d, m=%d, seed=%d%n", lambda, n, m, seed);

            ExpGenerator g = new ExpGenerator(seed);
            double[] arr = g.sample(n, lambda);

            // перші 5
            for (int i = 0; i < 5; i++)
                System.out.printf("x[%d]=%.6f%n", i, arr[i]);

            // статистики vs теорія
            double mu = mean(arr);
            double var = variance(arr);
            System.out.printf("Середнє:   %.6f  (теорія: %.6f)%n", mu, 1.0 / lambda);
            System.out.printf("Дисперсія: %.6f  (теорія: %.6f)%n", var, 1.0 / (lambda * lambda));

            double max = 0.0;
            for (double v : arr)
                if (v > max)
                    max = v;
            String title = String.format("Histogram Exp(λ=%.2f), n=%d, m=%d, seed=%d", lambda, n, m, seed);
            String out = String.format("exp_hist_%dbins_lambda%.2f_seed%d.png", m, lambda, seed);
            HistogramImage.saveRangePng(arr, m, 0.0, max, title, out, 900, 550);
            System.out.println("PNG: " + out);

            // *** χ²-перевірка — виклик з ОКРЕМОГО класу ***
            ExpChi2.runAndPrint(arr, lambda, m);
        }
    }
}
