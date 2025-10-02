package allTasks.common;

import org.knowm.xchart.BitmapEncoder;
import org.knowm.xchart.BitmapEncoder.BitmapFormat;
import org.knowm.xchart.CategoryChart;
import org.knowm.xchart.CategoryChartBuilder;

import java.util.ArrayList;
import java.util.List;

public final class HistogramImage {

    private HistogramImage() {}

    public static int[] binCountsUniform01(double[] data, int m) {
        int[] bins = new int[m];
        for (double x : data) {
            int idx = (int) (x * m);
            if (idx == m) idx = m - 1;       // страховка для x==1.0
            if (idx < 0) idx = 0;
            bins[idx]++;
        }
        return bins;
    }

    private static List<String> labelsUniform01(int m) {
        List<String> labels = new ArrayList<>(m);
        for (int i = 0; i < m; i++) {
            double L = i / (double) m;
            double R = (i + 1) / (double) m;
            labels.add(String.format("[%.2f;%.2f)", L, R));
        }
        return labels;
    }

    public static int[] binCountsRange(double[] data, int m, double min, double max) {
        int[] bins = new int[m];
        double width = (max - min) / m;
        for (double x : data) {
            int idx = (int) ((x - min) / (max - min) * m);
            if (idx < 0) idx = 0;
            if (idx >= m) idx = m - 1;       // включаємо max в останній бін
            bins[idx]++;
        }
        return bins;
    }

    private static List<String> labelsRange(int m, double min, double max) {
        List<String> labels = new ArrayList<>(m);
        double w = (max - min) / m;
        for (int i = 0; i < m; i++) {
            double L = min + i * w;
            double R = L + w;
            labels.add(String.format("[%.3f;%.3f)", L, R));
        }
        return labels;
    }

    private static void savePng(int[] bins, List<String> labels,
                                String title, String outFile,
                                int width, int height) throws Exception {

        CategoryChart chart = new CategoryChartBuilder()
                .width(width).height(height)
                .title(title)
                .xAxisTitle("Інтервали").yAxisTitle("Кількість")
                .build();


        chart.getStyler().setLegendVisible(false);
        chart.getStyler().setXAxisLabelRotation(90);

        List<Integer> y = new ArrayList<>(bins.length);
        for (int c : bins) y.add(c);
        chart.addSeries("counts", labels, y);

        BitmapEncoder.saveBitmap(chart, outFile, BitmapFormat.PNG);
    }


    public static void saveUniform01Png(double[] data, int m,
                                        String title, String outFile,
                                        int width, int height) throws Exception {
        int[] bins = binCountsUniform01(data, m);
        List<String> labels = labelsUniform01(m);
        savePng(bins, labels, title, outFile, width, height);
    }

    public static void saveRangePng(double[] data, int m, double min, double max,
                                    String title, String outFile,
                                    int width, int height) throws Exception {
        int[] bins = binCountsRange(data, m, min, max);
        List<String> labels = labelsRange(m, min, max);
        savePng(bins, labels, title, outFile, width, height);
    }

    public static void saveBinsPng(int[] bins,
                                   String title, String outFile,
                                   int width, int height) throws Exception {
        List<String> labels = labelsUniform01(bins.length);
        savePng(bins, labels, title, outFile, width, height);
    }
}
