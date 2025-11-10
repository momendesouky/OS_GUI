import javafx.application.Application;
import javafx.application.Platform;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import javafx.scene.paint.Color;
import javafx.scene.text.Font;
import javafx.stage.Stage;
import java.util.*;
import java.util.concurrent.*;
import javafx.scene.image.Image;

public class ServiceStationFX extends Application {

    private VBox queueBox;
    private HBox pumpsBox;
    private TextArea logArea;
    private buffer station;
    private ExecutorService carExecutor;
    private Label[] pumpLabels;
    private Label totalCarsLabel;
    private ProgressBar progressBar;
    public int totalCars;
    public int servedCars = 0;
    private boolean running = false;

    private Button startBtn, stopBtn;

    @Override
    public void start(Stage stage) {
      //  stage.getIcons().add(new Image("s/src/images/sc.jpg"));

        Label title = new Label("Car Wash Simulation");
        title.setFont(Font.font("Arial Black", 30));
        title.setTextFill(Color.WHITE);

        StackPane titleBar = new StackPane(title);
        titleBar.setPadding(new Insets(15));
        titleBar.setStyle("-fx-background-color: linear-gradient(to right, #004e92, #000428); "
                + "-fx-background-radius: 10; -fx-effect: dropshadow(gaussian, black, 10, 0, 0, 3);");

        TextField queueSizeField = new TextField();
        queueSizeField.setPromptText("Queue Size");
        TextField pumpCountField = new TextField();
        pumpCountField.setPromptText("Pump Count");
        TextField totalCarsField = new TextField();
        totalCarsField.setPromptText("Total Cars");

        queueSizeField.setPrefWidth(100);
        pumpCountField.setPrefWidth(100);
        totalCarsField.setPrefWidth(100);

        startBtn = new Button("▶ Start");
        startBtn.setStyle("-fx-background-color: #28a745; -fx-text-fill: white; -fx-font-weight: bold; "
                + "-fx-background-radius: 8; -fx-padding: 8 16;");
        stopBtn = new Button("⏹ Stop");
        stopBtn.setStyle("-fx-background-color: #dc3545; -fx-text-fill: white; -fx-font-weight: bold; "
                + "-fx-background-radius: 8; -fx-padding: 8 16;");
        stopBtn.setDisable(true);

        HBox controls = new HBox(15, queueSizeField, pumpCountField, totalCarsField, startBtn, stopBtn);
        controls.setAlignment(Pos.CENTER);
        controls.setPadding(new Insets(15));
        controls.setStyle("-fx-background-color: #f0f0f0; -fx-background-radius: 10;");

        queueBox = new VBox(10);
        queueBox.setAlignment(Pos.CENTER);
        queueBox.setPadding(new Insets(10));
        queueBox.setStyle("-fx-background-color: white; -fx-border-color: #2196f3; -fx-border-radius: 10; "
                + "-fx-background-radius: 10; -fx-border-width: 2;");
        queueBox.setPrefHeight(150);

        Label queueLabel = new Label("🚙 Car Queue");
        queueLabel.setFont(Font.font("Verdana", 18));
        VBox queueContainer = new VBox(10, queueLabel, queueBox);
        queueContainer.setAlignment(Pos.CENTER);

        pumpsBox = new HBox(20);
        pumpsBox.setAlignment(Pos.CENTER);
        pumpsBox.setPadding(new Insets(10));
        pumpsBox.setStyle("-fx-background-color: white; -fx-border-color: #2196f3; -fx-border-radius: 10; "
                + "-fx-background-radius: 10; -fx-border-width: 2;");

        Label pumpsLabel = new Label("⛽ Pumps");
        pumpsLabel.setFont(Font.font("Verdana", 18));
        VBox pumpsContainer = new VBox(10, pumpsLabel, pumpsBox);
        pumpsContainer.setAlignment(Pos.CENTER);

        totalCarsLabel = new Label("Total Cars Served: 0 / 0");
        totalCarsLabel.setFont(Font.font("Arial", 18));
        totalCarsLabel.setTextFill(Color.DARKBLUE);

        progressBar = new ProgressBar(0);
        progressBar.setPrefWidth(400);
        progressBar.setStyle("-fx-accent: #00b300;");

        VBox statsBox = new VBox(5, totalCarsLabel, progressBar);
        statsBox.setAlignment(Pos.CENTER);

        logArea = new TextArea();
        logArea.setEditable(false);
        logArea.setPrefHeight(180);
        logArea.setStyle("-fx-font-family: Consolas; -fx-font-size: 13; -fx-control-inner-background: #1e1e1e; "
                + "-fx-text-fill: #00ff00; -fx-background-radius: 10;");

        TitledPane logPane = new TitledPane("Event Log", logArea);
        logPane.setExpanded(true);
        logPane.setFont(Font.font("Verdana", 16));

        VBox root = new VBox(20, titleBar, controls, statsBox, pumpsContainer, queueContainer, logPane);
        root.setStyle("-fx-padding: 20; -fx-background-color: linear-gradient(to bottom, #f0f2f5, #2196f3);");
        root.setAlignment(Pos.TOP_CENTER);

        Scene scene = new Scene(root, 800, 650);
        stage.setScene(scene);
        stage.setTitle("Car Wash Simulation");
        stage.show();

        startBtn.setOnAction(e -> {
            if (running) return;
            try {
                int queueSize = Integer.parseInt(queueSizeField.getText());
                int pumpCount = Integer.parseInt(pumpCountField.getText());
                totalCars = Integer.parseInt(totalCarsField.getText());
                startSimulation(queueSize, pumpCount, totalCars);
                stopBtn.setDisable(false);
                running = true;
            } catch (Exception ex) {
                showError("⚠ Please enter valid numbers for all fields!");
            }
        });

        stopBtn.setOnAction(e -> stopSimulation());
    }

    private void startSimulation(int queueSize, int pumpCount, int totalCars) {
        queueBox.getChildren().clear();
        pumpsBox.getChildren().clear();
        logArea.clear();
        servedCars = 0;
        totalCarsLabel.setText("Total Cars Served: 0 / " + totalCars);
        progressBar.setProgress(0);

        pumpLabels = new Label[pumpCount];
        for (int i = 0; i < pumpCount; i++) {
            Label pumpLabel = new Label("Pump " + (i + 1) + " 🟢 Free");
            pumpLabel.setFont(Font.font("Arial", 16));
            pumpLabel.setTextFill(Color.GREEN);
            pumpLabel.setStyle("-fx-border-color: gray; -fx-background-color: white; -fx-border-radius: 8; "
                    + "-fx-background-radius: 8; -fx-padding: 8 16; -fx-effect: dropshadow(gaussian, lightgray, 4, 0, 0, 2);");
            pumpLabels[i] = pumpLabel;
            pumpsBox.getChildren().add(pumpLabel);
        }

        station = new buffer(queueSize, pumpCount, this);
        carExecutor = Executors.newFixedThreadPool(queueSize + pumpCount);
        for (int i = 1; i <= pumpCount; i++) {
            pump p = new pump(i, station);
            carExecutor.submit(p);
        }
        for (int i = 1; i <= totalCars; i++) {
            int carNo = i;
            carExecutor.submit(() -> {
                try {
                    Thread.sleep(500 + (int) (Math.random() * 1500));
                    new car(carNo, station).start();
                } catch (Exception ignored) {}
            });
        }

        startBtn.setDisable(true);
    }

    public void stopSimulation() {
        if (carExecutor != null && !carExecutor.isShutdown()) {
            carExecutor.shutdownNow();
            log("🛑 Simulation stopped.");
        }
        running = false;
        startBtn.setDisable(false);
        stopBtn.setDisable(true);
    }

    public void log(String message) {
        Platform.runLater(() -> logArea.appendText(message + "\n"));
    }

    public void updateQueue(Queue<car> cars) {
        Platform.runLater(() -> {
            queueBox.getChildren().clear();
            for (car c : cars) {
                Label carLabel = new Label("🚗 Car " + c.getNo());
                carLabel.setFont(Font.font("Arial", 16));
                carLabel.setTextFill(Color.DARKBLUE);
                carLabel.setStyle("-fx-background-color: #e3f2fd; -fx-padding: 6 15; "
                        + "-fx-border-color: #2196f3; -fx-border-radius: 10; "
                        + "-fx-background-radius: 10; -fx-font-weight: bold;");
                queueBox.getChildren().add(carLabel);
            }
        });
    }

    public void assignCarToPump(int pumpID, int carNo) {
        Platform.runLater(() -> {
            pumpLabels[pumpID - 1].setText("Pump " + pumpID + " 🔴 Car " + carNo);
            pumpLabels[pumpID - 1].setTextFill(Color.RED);
        });
    }

    public void releasePump(int pumpID) {
        Platform.runLater(() -> {
            pumpLabels[pumpID - 1].setText("Pump " + pumpID + " 🟢 Free");
            pumpLabels[pumpID - 1].setTextFill(Color.GREEN);
        });
    }

    public synchronized int incrementAndGetServed() {
        servedCars++;
        int s = servedCars;
        Platform.runLater(() -> {
            totalCarsLabel.setText("Total Cars Served: " + s + " / " + totalCars);
            progressBar.setProgress((double) s / totalCars);
        });
        if (s >= totalCars) {
            log("🏁 All cars have been served. Simulation ended.");
            stopSimulation();
        }
        return s;
    }

    private void showError(String message) {
        Alert alert = new Alert(Alert.AlertType.ERROR, message, ButtonType.OK);
        alert.setHeaderText("Input Error");
        alert.showAndWait();
    }

    public static void main(String[] args) {
        launch(args);
    }
}


class Semaphore {
    int value;
    public Semaphore(int v) { value = v; }
    public Semaphore() { value = 0; }
    public synchronized void P() {
        value--;
        if (value < 0) try { wait(); } catch (Exception ignored) {}
    }
    public synchronized void V() {
        value++;
        if (value <= 0) notify();
    }
}

class buffer {
    Queue<car> cars;
    Semaphore empty, full, mutex, pumps;
    ServiceStationFX gui;

    public buffer(int queueSize, int noPumps, ServiceStationFX g) {
        cars = new LinkedList<>();
        empty = new Semaphore(queueSize);
        full = new Semaphore();
        mutex = new Semaphore(1);
        pumps = new Semaphore(noPumps);
        gui = g;
    }

    public void Produce(car c) throws Exception {
        gui.log("🚗 Car " + c.getNo() + " arrived.");
        empty.P();
        mutex.P();
        cars.add(c);
        gui.updateQueue(cars);
        gui.log("🕓 Car " + c.getNo() + " is waiting.");
        mutex.V();
        full.V();
    }

    public void Consume(int pumpID) throws Exception {
        full.P();
        mutex.P();
        car c = cars.poll();
        gui.updateQueue(cars);
        mutex.V();

        pumps.P();
        gui.assignCarToPump(pumpID, c.getNo());
        gui.log("⛽ Pump " + pumpID + " is servicing Car " + c.getNo());
        Thread.sleep(2000);
        gui.log("✅ Pump " + pumpID + " finished Car " + c.getNo());
        gui.releasePump(pumpID);
        gui.incrementAndGetServed();
        pumps.V();
        empty.V();
    }
}

class car extends Thread {
    int carNo;
    buffer b;
    public car(int no, buffer buf) { carNo = no; b = buf; }
    public int getNo() { return carNo; }
    public void run() {
        try { b.Produce(this); } catch (Exception e) { e.printStackTrace(); }
    }
}

class pump extends Thread {
    int pumpID;
    buffer b;
    public pump(int id, buffer buf) { pumpID = id; b = buf; }
    public void run() {
        while (true) {
            try {
                b.Consume(pumpID);
            } catch (InterruptedException ie) {
                break;
            } catch (Exception e) {
                break;
            }
        }
    }
}
