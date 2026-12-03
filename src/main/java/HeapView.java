
import javafx.scene.layout.Pane;
import javafx.scene.paint.Color;
import javafx.scene.shape.Circle;
import javafx.scene.shape.Line;
import javafx.scene.text.Text;
import javafx.scene.text.Font;
import javafx.scene.text.FontWeight;
import javafx.scene.control.Tooltip;

public class HeapView extends Pane {

    public HeapView() {

        setPrefSize(700, 400);

        setStyle(
            "-fx-background-color: white;"
        );
    }

    public void drawHeap(Patient[] heap) {

        getChildren().clear();

        if (heap.length == 0) {

            setMinSize(700, 400);
            setPrefSize(700, 400);

            Text empty = new Text(
                30, 40, UiLanguage.text("Heap boş.", "Heap is empty.")
            );

            empty.setFont(
                Font.font("Segoe UI", 16)
            );

            empty.setFill(
                Color.web("#64748b")
            );

            getChildren().add(empty);

            return;
        }

        int count = Math.min(heap.length, 31);

        int lastLevel = getLevel(count - 1);

        double width = Math.max(
            700, Math.pow(2, lastLevel) * 65
        );

        double height = Math.max(
            400, 110 + lastLevel * 90
        );

        setMinSize(width, height);
        setPrefSize(width, height);

        // Draw connections between nodes

        for (int i = 1; i < count; i++) {

            int parent = (i - 1) / 2;

            Line line = new Line(
                getX(parent, width),
                getY(parent),
                getX(i, width),
                getY(i)
            );

            line.setStroke(
                Color.web("#94a3b8")
            );

            line.setStrokeWidth(2);

            getChildren().add(line);
        }

        // Draw patient nodes

        for (int i = 0; i < count; i++) {

            Patient patient = heap[i];

            double x = getX(i, width);
            double y = getY(i);

            Circle circle = new Circle(x, y, 22);

            if (patient.getPriority() == 1) {

                circle.setFill(
                    Color.web("#dc2626")
                );

            } else if (patient.getPriority() == 2) {

                circle.setFill(
                    Color.web("#d97706")
                );

            } else {

                circle.setFill(
                    Color.web("#059669")
                );
            }

            if (i == 0) {

                circle.setStroke(
                    Color.web("#0f172a")
                );

                circle.setStrokeWidth(3);
            }

            Text priority = new Text(
                String.valueOf(patient.getPriority())
            );

            priority.setFill(Color.WHITE);

            priority.setFont(
                Font.font(
                    "Segoe UI",
                    FontWeight.BOLD,
                    16
                )
            );

            priority.setX(
                x - priority.getLayoutBounds()
                    .getWidth() / 2
            );

            priority.setY(y + 5);

            Text id = new Text(
                "#" + patient.getId()
            );

            id.setFont(
                Font.font("Segoe UI", 12)
            );

            id.setX(
                x - id.getLayoutBounds()
                    .getWidth() / 2
            );

            id.setY(y + 38);

            Text index = new Text(
                "[" + i + "]"
            );

            index.setFont(
                Font.font("Segoe UI", 10)
            );

            index.setFill(
                Color.web("#64748b")
            );

            index.setX(
                x - index.getLayoutBounds()
                    .getWidth() / 2
            );

            index.setY(y + 52);

            Tooltip tooltip = new Tooltip(
                "Patient: " + patient.getName() +
                "\nID: " + patient.getId() +
                "\nAge: " + patient.getAge() +
                "\nPriority: " + patient.getPriority() +
                "\nHeap Index: " + i
            );

            Tooltip.install(circle, tooltip);
            Tooltip.install(priority, tooltip);

            getChildren().addAll(
                circle,
                priority,
                id,
                index
            );
        }

        if (heap.length > 31) {

            Text warning = new Text(
                20,
                height - 10,
                "Showing first 31 of " +
                heap.length + " patients."
            );

            warning.setFill(
                Color.web("#64748b")
            );

            getChildren().add(warning);
        }
    }

    private int getLevel(int index) {

        return 31 -
            Integer.numberOfLeadingZeros(index + 1);
    }

    private double getX(int index, double width) {

        int level = getLevel(index);

        int firstIndex = (1 << level) - 1;

        int position = index - firstIndex;

        double slots = 1 << level;

        return width * (position + 0.5) / slots;
    }

    private double getY(int index) {

        int level = getLevel(index);

        return 45 + level * 90;
    }
}
