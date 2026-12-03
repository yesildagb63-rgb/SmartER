
import javafx.geometry.Insets;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import javafx.scene.chart.*;
import javafx.concurrent.Task;
import java.util.Random;
import java.util.Arrays;

public class AnalyticsView extends VBox {

    private final ComboBox<Integer> sizeBox =
        new ComboBox<>();

    private final Button runButton =
        new Button(UiLanguage.text("Performans Testini Başlat", "Run Benchmark"));

    private final Label resultLabel =
        new Label(UiLanguage.text("Hasta sayısını seçip testi başlatın.", "Select patient count and run the test."));

    private final ProgressIndicator progress =
        new ProgressIndicator();

    private final BarChart<String, Number> chart;

    public AnalyticsView() {

        setSpacing(15);
        setPadding(new Insets(15));

        Label title = new Label(UiLanguage.text("Performans Analizi", "Performance Analytics"));
        title.getStyleClass().add("section-title");

        sizeBox.getItems().addAll(
            100, 1000, 10000, 100000
        );

        sizeBox.setValue(1000);

        progress.setPrefSize(28, 28);
        progress.setVisible(false);

        HBox controls = new HBox(
            12,
            new Label(UiLanguage.text("Hasta Sayısı:", "Patient Count:")),
            sizeBox,
            runButton,
            progress
        );

        CategoryAxis xAxis = new CategoryAxis();

        NumberAxis yAxis = new NumberAxis();
        yAxis.setLabel(UiLanguage.text("Çalışma Süresi (ms)", "Execution Time (ms)"));

        chart = new BarChart<>(xAxis, yAxis);

        chart.setTitle(UiLanguage.text("Algoritma Performansı", "Algorithm Performance"));
        chart.setAnimated(false);
        chart.setLegendVisible(false);

        VBox.setVgrow(chart, Priority.ALWAYS);

        resultLabel.setWrapText(true);

        Label complexity = new Label(
            UiLanguage.text("ZAMAN KARMAŞIKLIĞI\n\n", "TIME COMPLEXITY\n\n") +
            UiLanguage.text("FIFO Kuyruk: O(n)\n", "FIFO Queue: O(n)\n") +
            "Min Heap: O(n log n)\n" +
            UiLanguage.text("Doğrusal Arama: O(n^2)\n\n", "Linear Search: O(n^2)\n\n") +
            UiLanguage.text("Tüm yöntemler için alan karmaşıklığı: O(n).", "Space Complexity: O(n) for all methods.")
        );

        complexity.setStyle(
            "-fx-background-color: white;" +
            "-fx-padding: 15;" +
            "-fx-background-radius: 8;"
        );

        Label note = new Label(
            UiLanguage.text("FIFO hasta aciliyetini dikkate almaz. ", "FIFO does not consider patient urgency. ") +
            UiLanguage.text("Min Heap ve doğrusal arama aynı ", "Min Heap and Linear Search solve the same ") +
            UiLanguage.text("öncelik seçimi problemini çözer.", "priority selection problem.")
        );

        note.setWrapText(true);

        runButton.setOnAction(e -> runBenchmark());

        getChildren().addAll(
            title,
            controls,
            chart,
            resultLabel,
            complexity,
            note
        );
    }

    private void runBenchmark() {

        int n = sizeBox.getValue();

        runButton.setDisable(true);
        sizeBox.setDisable(true);
        progress.setVisible(true);

        resultLabel.setText(UiLanguage.text("Performans testi çalışıyor...", "Running benchmark..."));

        chart.getData().clear();

        Task<double[]> task = new Task<>() {

            @Override
            protected double[] call() {

                Patient[] warmup = generatePatients(500);

                // JVM warm-up
                for (int i = 0; i < 3; i++) {
                    measureFIFO(warmup);
                    measureHeap(warmup);
                    measureLinear(warmup);
                }

                Patient[] patients = generatePatients(n);

                double[] fifo = new double[5];
                double[] heap = new double[5];
                double[] linear = new double[5];

                for (int i = 0; i < 5; i++) {

                    fifo[i] = measureFIFO(patients);
                    heap[i] = measureHeap(patients);

                    if (n <= 10000) {
                        linear[i] = measureLinear(patients);
                    }
                }

                return new double[] {
                    median(fifo),
                    median(heap),
                    n <= 10000 ? median(linear) : -1
                };
            }
        };

        task.setOnSucceeded(e -> {

            showResults(task.getValue(), n);

            runButton.setDisable(false);
            sizeBox.setDisable(false);
            progress.setVisible(false);
        });

        task.setOnFailed(e -> {

            resultLabel.setText(
                UiLanguage.text("Performans testi başarısız: ", "Benchmark failed: ") +
                task.getException().getMessage()
            );

            runButton.setDisable(false);
            sizeBox.setDisable(false);
            progress.setVisible(false);
        });

        Thread thread = new Thread(task);
        thread.setDaemon(true);
        thread.start();
    }

    private Patient[] generatePatients(int n) {

        Random random = new Random(42);

        Patient[] patients = new Patient[n];

        for (int i = 0; i < n; i++) {

            patients[i] = new Patient(
                i + 1,
                "Patient " + (i + 1),
                random.nextInt(80) + 1,
                random.nextInt(3) + 1,
                i + 1
            );
        }

        return patients;
    }

    private double measureFIFO(Patient[] patients) {

        long start = System.nanoTime();

        MyQueue queue = new MyQueue();

        for (Patient p : patients) {
            queue.enqueue(p);
        }

        while (!queue.isEmpty()) {
            queue.dequeue();
        }

        return (System.nanoTime() - start) / 1000000.0;
    }

    private double measureHeap(Patient[] patients) {

        long start = System.nanoTime();

        MyPriorityQueue queue = new MyPriorityQueue();

        for (Patient p : patients) {
            queue.enqueue(p);
        }

        while (!queue.isEmpty()) {
            queue.dequeue();
        }

        return (System.nanoTime() - start) / 1000000.0;
    }

    private double measureLinear(Patient[] patients) {

        long start = System.nanoTime();

        LinearPriorityQueue queue =
            new LinearPriorityQueue(patients.length);

        for (Patient p : patients) {
            queue.enqueue(p);
        }

        while (!queue.isEmpty()) {
            queue.dequeue();
        }

        return (System.nanoTime() - start) / 1000000.0;
    }

    private double median(double[] values) {

        Arrays.sort(values);

        return values[values.length / 2];
    }

    private void showResults(double[] times, int n) {

        XYChart.Series<String, Number> series =
            new XYChart.Series<>();

        series.getData().add(
            new XYChart.Data<>(UiLanguage.text("FIFO Kuyruk", "FIFO Queue"), times[0])
        );

        series.getData().add(
            new XYChart.Data<>("Min Heap", times[1])
        );

        if (times[2] >= 0) {

            series.getData().add(
                new XYChart.Data<>(
                    UiLanguage.text("Doğrusal Arama", "Linear Search"), times[2]
                )
            );
        }

        chart.getData().setAll(series);

        String result = String.format(
            UiLanguage.text("Hasta sayısı: %,d%n", "Patients: %,d%n") +
            UiLanguage.text("FIFO Kuyruk: %.4f ms%n", "FIFO Queue: %.4f ms%n") +
            "Min Heap: %.4f ms%n",
            n, times[0], times[1]
        );

        if (times[2] >= 0) {

            result += String.format(
                UiLanguage.text("Doğrusal Arama: %.4f ms%n", "Linear Search: %.4f ms%n"),
                times[2]
            );

            if (times[1] > 0) {

                result += String.format(
                    UiLanguage.text("Doğrusal / Heap süre oranı: %.2fx%n", "Linear / Heap time ratio: %.2fx%n"),
                    times[2] / times[1]
                );
            }

        } else {

            result +=
                UiLanguage.text("O(n^2) maliyeti nedeniyle doğrusal arama atlandı.\n", "Linear Search skipped due to O(n^2) cost.\n");
        }

        result += UiLanguage.text("\n5 ölçümün medyanı.", "\nMedian of 5 measurements.");

        resultLabel.setText(result);
    }
}
