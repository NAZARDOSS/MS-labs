package lab3;

import java.util.*;
import java.util.concurrent.ThreadLocalRandom;

class RandomUtils {
    static double exp(double mean) {
        return -mean * Math.log(1 - ThreadLocalRandom.current().nextDouble());
    }

    static double unif(double a, double b) {
        return a + (b - a) * ThreadLocalRandom.current().nextDouble();
    }

    static double norm(double mean, double std) {
        double u1 = ThreadLocalRandom.current().nextDouble();
        double u2 = ThreadLocalRandom.current().nextDouble();
        double z = Math.sqrt(-2 * Math.log(u1)) * Math.cos(2 * Math.PI * u2);
        double v = mean + std * z;
        return v < 0 ? 0 : v;
    }

    static double erlang(int k, double mean) {
        double lambda = k / mean, product = 1.0;
        for (int i = 0; i < k; i++)
            product *= ThreadLocalRandom.current().nextDouble();
        return -Math.log(product) / lambda;
    }
}

abstract class Element {
    String name;
    double currentTime = 0.0;
    double nextEventTime = Double.POSITIVE_INFINITY;
    long outputCount = 0;

    Element(String name) {
        this.name = name;
    }

    abstract void onArrival();

    abstract void onEvent(Model model);

    void accumulateStatistics(double dt) {
    }

    void printResults(double totalTime) {
        System.out.printf("%s: кількість виходів = %d%n", name, outputCount);
    }
}

class Route {
    enum Type {
        PROBABILITY, PRIORITY
    }

    final Type type;
    final Element to;
    final double probability;
    final int priority;
    final CheckCondition condition;

    interface CheckCondition {
        boolean isOpen();
    }

    Route(Type type, Element to, double probability, int priority, CheckCondition condition) {
        this.type = type;
        this.to = to;
        this.probability = probability;
        this.priority = priority;
        this.condition = condition == null ? () -> true : condition;
    }

    static Route prob(Element to, double p) {
        return new Route(Type.PROBABILITY, to, p, 0, null);
    }

    static Route prio(Element to, int pr) {
        return new Route(Type.PRIORITY, to, 0.0, pr, null);
    }

    static Route prio(Element to, int pr, CheckCondition c) {
        return new Route(Type.PRIORITY, to, 0.0, pr, c);
    }

    boolean isOpen() {
        return condition.isOpen();
    }
}

class Source extends Element {
    enum Dist {
        EXP, NORM, UNIF, ERLANG, CONST
    }

    Dist dist;
    double p1, p2;
    double startAt;
    ArrayList<Route> routes = new ArrayList<>();

    Source(String name, Dist dist, double p1, double p2, double startAt) {
        super(name);
        this.dist = dist;
        this.p1 = p1;
        this.p2 = p2;
        this.startAt = startAt;
        this.nextEventTime = startAt;
    }

    void addRoute(Route r) {
        routes.add(r);
    }

    double sampleInterarrival() {
        switch (dist) {
            case EXP:
                return RandomUtils.exp(p1);
            case NORM:
                return RandomUtils.norm(p1, p2);
            case UNIF:
                return RandomUtils.unif(p1, p2);
            case ERLANG:
                return RandomUtils.erlang((int) Math.round(p1), p2);
            default:
                return p1; // CONST
        }
    }

    Element pickNextByProbability() {
        double sum = 0.0;
        for (int i = 0; i < routes.size(); i++)
            if (routes.get(i).isOpen())
                sum += routes.get(i).probability;
        if (sum == 0)
            return null;
        double u = ThreadLocalRandom.current().nextDouble() * sum, acc = 0.0;
        for (int i = 0; i < routes.size(); i++) {
            Route r = routes.get(i);
            if (!r.isOpen())
                continue;
            acc += r.probability;
            if (u <= acc)
                return r.to;
        }
        for (int i = routes.size() - 1; i >= 0; i--)
            if (routes.get(i).isOpen())
                return routes.get(i).to;
        return null;
    }

    Element pickNextByPriority() {
        // обираємо найвищий доступний пріоритет
        Route best = null;
        for (int i = 0; i < routes.size(); i++) {
            Route r = routes.get(i);
            if (!r.isOpen())
                continue;
            if (best == null || r.priority > best.priority)
                best = r;
        }
        return best == null ? null : best.to;
    }

    @Override
    void onArrival() {
    }

    @Override
    void onEvent(Model model) {
        outputCount++;
        if (!routes.isEmpty()) {
            Element next;
            if (routes.get(0).type == Route.Type.PROBABILITY)
                next = pickNextByProbability();
            else
                next = pickNextByPriority();
            if (next != null)
                next.onArrival();
        }
        nextEventTime = currentTime + sampleInterarrival();
    }

    @Override
    void printResults(double totalTime) {
        System.out.printf("Джерело %s: згенеровано заявок = %d%n", name, outputCount);
    }
}

class ServerNode extends Element {
    enum QueueDiscipline {
        FIFO, LIFO
    }

    enum Dist {
        EXP, NORM, UNIF, ERLANG, CONST
    }

    Dist dist;
    double p1, p2;

    int serversCount;
    int queueCapacity;
    QueueDiscipline queueDiscipline;

    ArrayList<Route> routes = new ArrayList<>();

    boolean[] serverBusy;
    double[] serverFinishTime;
    double[] serverWorkTime;
    ArrayDeque<Double> queueArrivalTimes = new ArrayDeque<>();

    long processed = 0;
    long failures = 0;
    double queueArea = 0.0;
    double totalWaitTime = 0.0;

    ServerNode(String name, int serversCount, int queueCapacity,
            QueueDiscipline queueDiscipline, Dist dist, double p1, double p2) {
        super(name);
        this.serversCount = serversCount;
        this.queueCapacity = queueCapacity;
        this.queueDiscipline = queueDiscipline;
        this.dist = dist;
        this.p1 = p1;
        this.p2 = p2;

        this.serverBusy = new boolean[serversCount];
        this.serverFinishTime = new double[serversCount];
        this.serverWorkTime = new double[serversCount];
        for (int i = 0; i < serversCount; i++)
            serverFinishTime[i] = Double.POSITIVE_INFINITY;
        updateNextEventTime();
    }

    void addRoute(Route r) {
        routes.add(r);
    }

    double sampleService() {
        switch (dist) {
            case EXP:
                return RandomUtils.exp(p1);
            case NORM:
                return RandomUtils.norm(p1, p2);
            case UNIF:
                return RandomUtils.unif(p1, p2);
            case ERLANG:
                return RandomUtils.erlang((int) Math.round(p1), p2);
            default:
                return p1; // CONST
        }
    }

    int findFreeServer() {
        for (int i = 0; i < serversCount; i++)
            if (!serverBusy[i])
                return i;
        return -1;
    }

    int argMin(double[] a) {
        double min = Double.POSITIVE_INFINITY;
        int idx = -1;
        for (int i = 0; i < a.length; i++)
            if (a[i] < min) {
                min = a[i];
                idx = i;
            }
        return idx;
    }

    void updateNextEventTime() {
        double min = Double.POSITIVE_INFINITY;
        for (int i = 0; i < serversCount; i++)
            if (serverFinishTime[i] < min)
                min = serverFinishTime[i];
        nextEventTime = min;
    }

    @Override
    void onArrival() {
        int serverIndex = findFreeServer();
        if (serverIndex >= 0) {
            double service = sampleService();
            serverBusy[serverIndex] = true;
            serverFinishTime[serverIndex] = currentTime + service;
            serverWorkTime[serverIndex] += service;
        } else {
            if (queueArrivalTimes.size() < queueCapacity) {
                if (queueDiscipline == QueueDiscipline.FIFO)
                    queueArrivalTimes.addLast(currentTime);
                else
                    queueArrivalTimes.addFirst(currentTime);
            } else {
                failures++;
            }
        }
        updateNextEventTime();
    }

    @Override
    void onEvent(Model model) {
        int idx = argMin(serverFinishTime);
        if (idx < 0)
            return;

        serverBusy[idx] = false;
        serverFinishTime[idx] = Double.POSITIVE_INFINITY;
        processed++;
        outputCount++;

        Element next = null;
        if (!routes.isEmpty()) {
            if (routes.get(0).type == Route.Type.PROBABILITY) {
                // тимчасово ігноруємо закриті, як базовий варіант
                double sum = 0.0;
                for (int i = 0; i < routes.size(); i++)
                    sum += routes.get(i).probability;
                double u = ThreadLocalRandom.current().nextDouble() * sum, acc = 0.0;
                for (int i = 0; i < routes.size(); i++) {
                    acc += routes.get(i).probability;
                    if (u <= acc) {
                        next = routes.get(i).to;
                        break;
                    }
                }
                if (next == null)
                    next = routes.get(routes.size() - 1).to;
            } else {
                // пріоритет: беремо найвищий пріоритет (перший у списку з найбільшим priority)
                Route best = routes.get(0);
                for (int i = 1; i < routes.size(); i++)
                    if (routes.get(i).priority > best.priority)
                        best = routes.get(i);
                next = best.to;
            }
        }
        if (next != null)
            next.onArrival();

        while (!queueArrivalTimes.isEmpty()) {
            int free = findFreeServer();
            if (free < 0)
                break;
            double arrivalTime = queueArrivalTimes.pollFirst();
            double service = sampleService();
            serverBusy[free] = true;
            serverFinishTime[free] = currentTime + service;
            serverWorkTime[free] += service;
            totalWaitTime += (currentTime - arrivalTime);
        }
        updateNextEventTime();
    }

    @Override
    void accumulateStatistics(double dt) {
        queueArea += queueArrivalTimes.size() * dt;
    }

    @Override
    void printResults(double totalTime) {
        double averageQueue = queueArea / totalTime;
        double utilizationSum = 0.0;
        for (int i = 0; i < serversCount; i++)
            utilizationSum += serverWorkTime[i] / totalTime;
        double averageUtilization = utilizationSum / serversCount;
        double failureShare = (processed + failures) > 0 ? (failures * 1.0 / (processed + failures)) : 0.0;
        double averageWait = processed > 0 ? (totalWaitTime / processed) : 0.0;

        System.out.printf("Вузол %s%n", name);
        System.out.printf("- Обслуговано: %d%n", processed);
        System.out.printf("- Відмовлено: %d (частка відмов = %.2f%%)%n", failures, failureShare * 100);
        System.out.printf("- Середня довжина черги = %.4f%n", averageQueue);
        System.out.printf("- Середній час очікування в черзі = %.4f%n", averageWait);
        System.out.printf("- Середнє завантаження каналів = %.2f%%, кількість каналів = %d%n",
                averageUtilization * 100, serversCount);
        System.out.print("- Завантаження по каналах: ");
        for (int i = 0; i < serversCount; i++) {
            double u = (serverWorkTime[i] / totalTime) * 100.0;
            System.out.printf("%s%.2f%%", (i == 0 ? "" : ", "), u);
        }
        System.out.println();
    }
}

class Model {
    ArrayList<Element> elements = new ArrayList<>();
    double currentTime = 0.0;

    void add(Element e) {
        elements.add(e);
    }

    void run(double timeLimit) {
        while (currentTime < timeLimit) {
            double nextTime = Double.POSITIVE_INFINITY;
            Element eventElement = null;

            for (int i = 0; i < elements.size(); i++) {
                Element e = elements.get(i);
                if (e.nextEventTime < nextTime) {
                    nextTime = e.nextEventTime;
                    eventElement = e;
                }
            }
            if (eventElement == null || Double.isInfinite(nextTime))
                break;

            double dt = nextTime - currentTime;
            for (int i = 0; i < elements.size(); i++)
                elements.get(i).accumulateStatistics(dt);

            currentTime = nextTime;
            for (int i = 0; i < elements.size(); i++)
                elements.get(i).currentTime = currentTime;

            eventElement.onEvent(this);
        }

        System.out.println();
        System.out.println("===== Підсумки імітації =====");
        for (int i = 0; i < elements.size(); i++)
            elements.get(i).printResults(currentTime);
        System.out.printf("Загальний час моделювання: %.3f%n", currentTime);
        System.out.println("=============================");
    }
}

public class Main {
    public static void main(String[] args) {
        // приклад: джерело -> вузол1 -> вузол2
        Source source = new Source("SRC", Source.Dist.EXP, 2.0, 0.0, 0.0); // інтервали прибуття ~ Exp(mean=2)
        ServerNode node1 = new ServerNode("N1", 2, 10, ServerNode.QueueDiscipline.FIFO,
                ServerNode.Dist.EXP, 1.0, 0.0); // 2 канали, Exp(mean=1)
        ServerNode node2 = new ServerNode("N2", 3, 5, ServerNode.QueueDiscipline.FIFO,
                ServerNode.Dist.UNIF, 0.5, 1.5); // 3 канали, Unif[0.5;1.5]

        // маршрути
        source.addRoute(Route.prob(node1, 0.6));
        source.addRoute(Route.prob(node2, 0.4));
        node1.addRoute(Route.prio(node2, 10)); // приклад пріоритетного переходу

        Model model = new Model();
        model.add(source);
        model.add(node1);
        model.add(node2);

        model.run(10000.0);
    }
}