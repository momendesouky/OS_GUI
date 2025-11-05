import javafx.application.Application;
import javafx.application.Platform;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import javafx.scene.paint.Color;
import javafx.scene.text.Font;
import javafx.stage.Stage;
import java.util.*;
import java.util.concurrent.*;

public class ServiceStationFX extends Application {

    private VBox queueBox;
    private HBox pumpsBox;
    private TextArea logArea;
    private buffer station;
    private ExecutorService carExecutor;
    private Label[] pumpLabels;
    private Label totalCarsLabel;
    public int totalCars;
    public int servedCars = 0;
    private boolean running = false;

    private Button startBtn, stopBtn;

    @Override
    public void start(Stage stage) {
        Label title = new Label("🚗 Service Station Simulator");
        title.setFont(Font.font("Arial", 28));
        title.setTextFill(Color.DARKBLUE);
        TextField queueSizeField = new TextField();
        queueSizeField.setPromptText("Queue Size");
        TextField pumpCountField = new TextField();
        pumpCountField.setPromptText("Pump Count");
        TextField totalCarsField = new TextField();
        totalCarsField.setPromptText("Total Cars");

        startBtn = new Button("Start Simulation");
        startBtn.setStyle("-fx-background-color: darkgreen; -fx-text-fill: white; -fx-font-size: 14px;");

        stopBtn = new Button("Stop");
        stopBtn.setStyle("-fx-background-color: darkred; -fx-text-fill: white; -fx-font-size: 14px;");
        stopBtn.setDisable(true);
        HBox controls = new HBox(15, queueSizeField, pumpCountField, totalCarsField, startBtn, stopBtn);
        controls.setStyle("-fx-alignment: center; -fx-padding: 10;");
        queueBox = new VBox(10);
        queueBox.setStyle("-fx-border-color: gray; -fx-border-width: 2; -fx-padding: 10; "
                + "-fx-alignment: center; -fx-background-color: white;");
        queueBox.setPrefHeight(150);
        queueBox.setPrefWidth(400);
        Label queueLabel = new Label("🚙 Car Queue");
        queueLabel.setFont(Font.font(18));
        VBox queueContainer = new VBox(5, queueLabel, queueBox);
        queueContainer.setStyle("-fx-alignment: center;");
        pumpsBox = new HBox(15);
        pumpsBox.setStyle("-fx-border-color: gray; -fx-border-width: 2; -fx-padding: 10; -fx-alignment: center; "
                + "-fx-background-color: white;");
        Label pumpsLabel = new Label("⛽ Pumps");
        pumpsLabel.setFont(Font.font(18));
        VBox pumpsContainer = new VBox(5, pumpsLabel, pumpsBox);
        pumpsContainer.setStyle("-fx-alignment: center;");
        totalCarsLabel = new Label("Total Cars Served: 0 / 0");
        totalCarsLabel.setFont(Font.font("Arial", 18));
        totalCarsLabel.setTextFill(Color.DARKRED);
        logArea = new TextArea();
        logArea.setEditable(false);
        logArea.setPrefHeight(180);
        logArea.setStyle("-fx-font-family: Consolas; -fx-font-size: 13;");

        VBox root = new VBox(20, title, controls, totalCarsLabel, pumpsContainer, queueContainer, logArea);
        root.setStyle("-fx-padding: 20; -fx-background-color: lightgray;");

        Scene scene = new Scene(root, 740, 520);
        stage.setScene(scene);
        stage.setTitle("Service Station FX");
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
                showError("Please enter valid numbers for all fields!");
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

        pumpLabels = new Label[pumpCount];
        for (int i = 0; i < pumpCount; i++) {
            Label pumpLabel = new Label("Pump " + (i + 1) + " 🟢 Free");
            pumpLabel.setFont(Font.font("Arial", 16));
            pumpLabel.setTextFill(Color.GREEN);
            pumpLabel.setStyle("-fx-border-color: black; -fx-padding: 8; -fx-background-color: white;");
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
                carLabel.setStyle("-fx-background-color: white; -fx-padding: 6 15; "
                        + "-fx-border-color: darkblue; -fx-border-radius: 10; "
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
        Platform.runLater(() -> totalCarsLabel.setText("Total Cars Served: " + s + " / " + totalCars));
        if (s >= totalCars) {
            log("🏁 All cars have been served. Simulation ended.");
            stopSimulation();
        }
        return s;
    }

    private void showError(String message) {
        Alert alert = new Alert(Alert.AlertType.ERROR, message, ButtonType.OK);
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
