package allTasks.second;

import allTasks.common.UniformBase;
import allTasks.common.HistogramImage;


public class SecondGenerator {

    private final UniformBase base;

    public SecondGenerator(long seed) {
        this.base = new UniformBase(seed); // базове U(0,1) з фіксованим seed
    }

    // μ = sum_{i=1..12} ξ_i - 6
    private double mu12() {
        double s = 0.0;
        for (int i = 0; i < 12; i++) s += base.uniform01();
        return s - 6.0;
    }

    // x = σ * μ + a
    public double normalCLT(double a, double sigma) {
        return a + sigma * mu12();
    }

    // вибірка з n значень
    public double[] sample(int n, double a, double sigma) {
        double[] arr = new double[n];
        for (int i = 0; i < n; i++) arr[i] = normalCLT(a, sigma);
        return arr;
    }

    // --- утиліти для звіту (як у попередніх класах) ---
    public static double mean(double[] data) {
        double s = 0.0;
        for (double x : data) s += x;
        return s / data.length;
    }

    public static double variance(double[] data) {
        double mu = mean(data);
        double s2 = 0.0;
        for (double x : data) { double d = x - mu; s2 += d * d; }
        return s2 / (data.length - 1); // незміщена оцінка
    }

    public static void main(String[] args) throws Exception {
        int n = 1000;
        int m = 20;         
        double a = 2.0;     
        double sigma = 1.5;
        long seed = 123L;  

        SecondGenerator g = new SecondGenerator(seed);
        double[] arr = g.sample(n, a, sigma);

        
        for (int i = 0; i < 5; i++)
            System.out.printf("x[%d]=%.6f%n", i, arr[i]);

    
        double mu = mean(arr);
        double var = variance(arr);
        System.out.printf("Середнє:   %.6f  (очікувано ~ %.6f)%n", mu, a);
        System.out.printf("Дисперсія: %.6f  (очікувано ~ %.6f)%n", var, sigma * sigma);

    
        double min = arr[0], max = arr[0];
        for (int i = 1; i < arr.length; i++) {
            if (arr[i] < min) min = arr[i];
            if (arr[i] > max) max = arr[i];
        }

        String title = String.format("Histogram N(a=%.2f, σ=%.2f) via 12U, n=%d, m=%d, seed=%d",
                a, sigma, n, m, seed);
        String out = String.format("normal12_hist_%dbins_a%.2f_sigma%.2f_seed%d.png",
                m, a, sigma, seed);
        HistogramImage.saveRangePng(arr, m, min, max, title, out, 900, 550);
        
        NormalChi2.runAndPrint(arr, a, sigma, m);
    }
}
