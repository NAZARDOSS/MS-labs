package lab2;

import java.util.concurrent.ThreadLocalRandom;
import java.util.ArrayDeque;
import java.util.Deque;

// final class FunRand {
//     static double exp(double mean) {
//         double u = 1.0 - ThreadLocalRandom.current().nextDouble(); // U∈(0,1]
//         return -mean * Math.log(u);
//     }
// }

class SingleServerQueueModel {

    // Параметри
    private final double meanInterarrival;
    private final double meanService;
    private final int maxQueue;
    private final double timeLimit;

    private double t = 0.0;
    private double tNextArrival = 0.0;
    private double tNextDeparture = Double.POSITIVE_INFINITY;

    private boolean busy = false;
    private final Deque<Double> queue = new ArrayDeque<>();

    private int numCreated = 0;
    private int numProcessed = 0;
    private int numRejected = 0;

    private double areaQueue = 0.0; // ∫ Q(t) dt
    private double areaBusy = 0.0; // ∫ 1{busy}(t) dt
    private double sumWaitInQueue = 0.0; // сума очікувань у черзі

    SingleServerQueueModel(double meanInterarrival, double meanService,
            int maxQueue, double timeLimit) {
        this.meanInterarrival = meanInterarrival;
        this.meanService = meanService;
        this.maxQueue = maxQueue;
        this.timeLimit = timeLimit;
        reset();
    }

    private void reset() {
        t = 0.0;
        busy = false;
        queue.clear();

        numCreated = 0;
        numProcessed = 0;
        numRejected = 0;

        areaQueue = 0.0;
        areaBusy = 0.0;
        sumWaitInQueue = 0.0;

        tNextArrival = FunRand.exp(meanInterarrival);
        tNextDeparture = Double.POSITIVE_INFINITY;
    }

    public void simulate() {
        while (t < timeLimit) {
            double tNext = Math.min(tNextArrival, tNextDeparture);

            if (tNext > timeLimit) {
                accumulateAreas(timeLimit - t);
                t = timeLimit;
                break;
            }

            accumulateAreas(tNext - t);
            t = tNext;

            if (tNextArrival <= tNextDeparture) {
                onArrival();
            } else {
                onDeparture();
            }
        }
    }

    private void accumulateAreas(double dt) {
        areaQueue += queue.size() * dt;
        areaBusy += (busy ? 1.0 : 0.0) * dt;
    }

    private void onArrival() {
        numCreated++;
        tNextArrival = t + FunRand.exp(meanInterarrival);

        if (!busy) {
            busy = true;
            tNextDeparture = t + FunRand.exp(meanService);
        } else {
            if (queue.size() < maxQueue) {
                queue.addLast(t);
            } else {
                numRejected++;
            }
        }
    }

    private void onDeparture() {
        numProcessed++;

        if (!queue.isEmpty()) {
            double arrivalTime = queue.removeFirst();
            sumWaitInQueue += (t - arrivalTime);
            tNextDeparture = t + FunRand.exp(meanService);
            busy = true;
        } else {
            busy = false;
            tNextDeparture = Double.POSITIVE_INFINITY;
        }
    }

    // Метрики
    public double getAvgQueueLength() { // ⟨Q⟩ (без того, хто на сервері)
        return (t > 0.0) ? areaQueue / t : 0.0;
    }

    public double getUtilization() {
        return (t > 0.0) ? areaBusy / t : 0.0;
    }

    public double getAvgWaitInQueue() {
        return (numProcessed > 0) ? (sumWaitInQueue / numProcessed) : 0.0;
    }

    public double getRefusalProbability() {
        return (numCreated > 0) ? ((double) numRejected / numCreated) : 0.0;
    }

    public int getNumCreated() {
        return numCreated;
    }

    public int getNumProcessed() {
        return numProcessed;
    }

    public int getNumRejected() {
        return numRejected;
    }

    public double getTime() {
        return t;
    }
}

public class Single {
    public static void main(String[] args) {
        double meanInterarrival = 2.0;
        double meanService = 1.5;
        int maxQueue = 5;
        double timeLimit = 10_000;

        SingleServerQueueModel model = new SingleServerQueueModel(meanInterarrival, meanService, maxQueue, timeLimit);

        model.simulate();

        System.out.println("=== РЕЗУЛЬТАТИ ===");
        System.out.printf("Час моделювання:          %.2f%n", model.getTime());
        System.out.printf("Створено заявок:          %d%n", model.getNumCreated());
        System.out.printf("Оброблено заявок:         %d%n", model.getNumProcessed());
        System.out.printf("Відмовлено (черга повна): %d%n", model.getNumRejected());
        System.out.printf("Ймовірність відмови:      %.4f%n", model.getRefusalProbability());
        System.out.printf("Середня довжина черги:    %.4f%n", model.getAvgQueueLength());
        System.out.printf("Середній час очікування:  %.4f%n", model.getAvgWaitInQueue());
        System.out.printf("Завантаження сервера:     %.4f%n", model.getUtilization());
    }
}
