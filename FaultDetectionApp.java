import javafx.application.Application;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import javafx.stage.Stage;
import javafx.geometry.*;
import java.net.URI;
import java.io.*;
import java.net.*;
import java.net.ConnectException;
import java.net.SocketTimeoutException;
import org.json.JSONObject;
import org.json.JSONArray;
import javafx.collections.*;
import javafx.animation.*;
import javafx.util.Duration;
import javafx.scene.effect.DropShadow;
import javafx.scene.paint.Color;

public class FaultDetectionApp extends Application {

    private TableView<Record> table;
    private ObservableList<Record> dataList;
    private Label recordCountLabel;
    private Label resultLabel;
    private Label statNormal;
    private Label statFault;
    private Label statTotal;
    private int normalCount = 0;
    private int faultCount = 0;

    public static void main(String[] args) {
        launch(args);
    }

    @Override
    @SuppressWarnings("deprecation")
    public void start(Stage stage) {
        stage.setTitle("AI Based Fault Detection System");

        // ════════════════════════════════════════════════
        //  HEADER SECTION
        // ════════════════════════════════════════════════
        Label titleLabel = new Label("⚙  AI Fault Detection System");
        titleLabel.getStyleClass().add("title-label");

        Label subtitleLabel = new Label("Real-time industrial sensor monitoring & anomaly detection");
        subtitleLabel.getStyleClass().add("subtitle-label");

        VBox titleBox = new VBox(2, titleLabel, subtitleLabel);
        titleBox.setAlignment(Pos.CENTER_LEFT);

        Label statusBadge = new Label("● SYSTEM ONLINE");
        statusBadge.getStyleClass().add("status-indicator");

        Region headerSpacer = new Region();
        HBox.setHgrow(headerSpacer, Priority.ALWAYS);

        HBox headerBar = new HBox(titleBox, headerSpacer, statusBadge);
        headerBar.setAlignment(Pos.CENTER);
        headerBar.getStyleClass().add("header-bar");

        // ════════════════════════════════════════════════
        //  INPUT SECTION
        // ════════════════════════════════════════════════
        Label sectionTitle = new Label("Sensor Data Input");
        sectionTitle.getStyleClass().add("section-title");

        // Create tooltips with normal ranges
        Tooltip vibrationTip = new Tooltip("Normal range: 0.01 - 0.06");
        Tooltip temperatureTip = new Tooltip("Normal range: 60 - 85");
        Tooltip pressureTip = new Tooltip("Normal range: 1.0 - 1.5");

        // ── Vibration Input ──
        Label iconV = new Label("〰");
        iconV.getStyleClass().add("input-icon");
        Label lblV = new Label("Vibration");
        lblV.getStyleClass().add("field-label");
        TextField txtV = new TextField();
        txtV.setPromptText("e.g. 0.03");
        Tooltip.install(txtV, vibrationTip);
        HBox.setHgrow(txtV, Priority.ALWAYS);
        Label hintV = new Label("Range: 0.01 – 0.06");
        hintV.getStyleClass().add("range-hint");
        VBox fieldV = new VBox(2, lblV, txtV, hintV);
        HBox.setHgrow(fieldV, Priority.ALWAYS);
        HBox rowV = new HBox(10, iconV, fieldV);
        rowV.setAlignment(Pos.CENTER_LEFT);
        rowV.getStyleClass().add("input-row");

        // ── Temperature Input ──
        Label iconT = new Label("🌡");
        iconT.getStyleClass().add("input-icon");
        Label lblT = new Label("Temperature (°C)");
        lblT.getStyleClass().add("field-label");
        TextField txtT = new TextField();
        txtT.setPromptText("e.g. 72");
        Tooltip.install(txtT, temperatureTip);
        HBox.setHgrow(txtT, Priority.ALWAYS);
        Label hintT = new Label("Range: 60 – 85");
        hintT.getStyleClass().add("range-hint");
        VBox fieldT = new VBox(2, lblT, txtT, hintT);
        HBox.setHgrow(fieldT, Priority.ALWAYS);
        HBox rowT = new HBox(10, iconT, fieldT);
        rowT.setAlignment(Pos.CENTER_LEFT);
        rowT.getStyleClass().add("input-row");

        // ── Pressure Input ──
        Label iconP = new Label("⏲");
        iconP.getStyleClass().add("input-icon");
        Label lblP = new Label("Pressure (atm)");
        lblP.getStyleClass().add("field-label");
        TextField txtP = new TextField();
        txtP.setPromptText("e.g. 1.2");
        Tooltip.install(txtP, pressureTip);
        HBox.setHgrow(txtP, Priority.ALWAYS);
        Label hintP = new Label("Range: 1.0 – 1.5");
        hintP.getStyleClass().add("range-hint");
        VBox fieldP = new VBox(2, lblP, txtP, hintP);
        HBox.setHgrow(fieldP, Priority.ALWAYS);
        HBox rowP = new HBox(10, iconP, fieldP);
        rowP.setAlignment(Pos.CENTER_LEFT);
        rowP.getStyleClass().add("input-row");

        // ── Buttons ──
        Button btnPredict = new Button("⚡  Predict Fault");
        Button btnViewDB = new Button("📊  View Database");
        Button btnClear = new Button("✕  Clear");

        btnPredict.getStyleClass().add("accent-button");
        btnViewDB.getStyleClass().add("secondary-button");
        btnClear.getStyleClass().add("danger-button");

        Region btnSpacer = new Region();
        HBox.setHgrow(btnSpacer, Priority.ALWAYS);

        HBox buttonBox = new HBox(14, btnPredict, btnViewDB, btnSpacer, btnClear);
        buttonBox.setAlignment(Pos.CENTER_LEFT);
        buttonBox.getStyleClass().add("button-box");

        // ── Result Display ──
        resultLabel = new Label("");
        resultLabel.getStyleClass().add("result-label");
        HBox resultBox = new HBox(resultLabel);
        resultBox.getStyleClass().add("result-box");
        resultBox.setAlignment(Pos.CENTER);
        resultBox.setVisible(false);
        resultBox.setManaged(false);

        // Assemble Input Card
        VBox inputBox = new VBox(12, sectionTitle, rowV, rowT, rowP, buttonBox, resultBox);
        inputBox.setPadding(new Insets(20, 24, 20, 24));
        inputBox.getStyleClass().add("input-box");

        // ════════════════════════════════════════════════
        //  TABLE SECTION
        // ════════════════════════════════════════════════
        Label tableTitle = new Label("📋  Prediction History");
        tableTitle.getStyleClass().add("table-header-label");

        recordCountLabel = new Label("0 records");
        recordCountLabel.getStyleClass().add("record-count-label");

        Region tableSpacer = new Region();
        HBox.setHgrow(tableSpacer, Priority.ALWAYS);

        HBox tableHeader = new HBox(10, tableTitle, tableSpacer, recordCountLabel);
        tableHeader.setAlignment(Pos.CENTER);
        tableHeader.setPadding(new Insets(0, 0, 6, 0));

        // Table setup
        table = new TableView<>();
        dataList = FXCollections.observableArrayList();

        TableColumn<Record, String> colVib = new TableColumn<>("Vibration");
        colVib.setCellValueFactory(r -> r.getValue().vibrationProperty());

        TableColumn<Record, String> colTemp = new TableColumn<>("Temperature");
        colTemp.setCellValueFactory(r -> r.getValue().temperatureProperty());

        TableColumn<Record, String> colPres = new TableColumn<>("Pressure");
        colPres.setCellValueFactory(r -> r.getValue().pressureProperty());

        TableColumn<Record, String> colStat = new TableColumn<>("Status");
        colStat.setCellValueFactory(r -> r.getValue().statusProperty());

        table.getColumns().addAll(java.util.Arrays.asList(colVib, colTemp, colPres, colStat));
        table.setItems(dataList);
        table.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY);
        table.setPlaceholder(new Label("No predictions yet — enter sensor data above"));
        colVib.setMinWidth(110);
        colTemp.setMinWidth(120);
        colPres.setMinWidth(110);
        colStat.setMinWidth(160);

        VBox tableSection = new VBox(6, tableHeader, table);
        VBox.setVgrow(table, Priority.ALWAYS);

        // ════════════════════════════════════════════════
        //  STATISTICS BAR
        // ════════════════════════════════════════════════
        statTotal = new Label("0");
        statTotal.getStyleClass().add("stat-value");
        Label statTotalLabel = new Label("Total");
        statTotalLabel.getStyleClass().add("stat-label");
        VBox cardTotal = new VBox(2, statTotal, statTotalLabel);
        cardTotal.setAlignment(Pos.CENTER);
        cardTotal.getStyleClass().add("stat-card");
        HBox.setHgrow(cardTotal, Priority.ALWAYS);

        statNormal = new Label("0");
        statNormal.getStyleClass().add("stat-value");
        statNormal.setStyle("-fx-text-fill: #34d399;");
        Label statNormalLabel = new Label("Normal");
        statNormalLabel.getStyleClass().add("stat-label");
        VBox cardNormal = new VBox(2, statNormal, statNormalLabel);
        cardNormal.setAlignment(Pos.CENTER);
        cardNormal.getStyleClass().add("stat-card");
        HBox.setHgrow(cardNormal, Priority.ALWAYS);

        statFault = new Label("0");
        statFault.getStyleClass().add("stat-value");
        statFault.setStyle("-fx-text-fill: #f87171;");
        Label statFaultLabel = new Label("Faults");
        statFaultLabel.getStyleClass().add("stat-label");
        VBox cardFault = new VBox(2, statFault, statFaultLabel);
        cardFault.setAlignment(Pos.CENTER);
        cardFault.getStyleClass().add("stat-card");
        HBox.setHgrow(cardFault, Priority.ALWAYS);

        HBox statsBar = new HBox(12, cardTotal, cardNormal, cardFault);
        statsBar.setAlignment(Pos.CENTER);

        // ════════════════════════════════════════════════
        //  BUTTON ACTIONS
        // ════════════════════════════════════════════════

        // Clear Button
        btnClear.setOnAction(e -> {
            txtV.clear();
            txtT.clear();
            txtP.clear();
            resultBox.setVisible(false);
            resultBox.setManaged(false);
        });

        // Predict Button Action
        btnPredict.setOnAction(e -> {
            try {
                // added basic empty-input validation to avoid parsing errors
                String sv = txtV.getText() == null ? "" : txtV.getText().trim();
                String st = txtT.getText() == null ? "" : txtT.getText().trim();
                String sp = txtP.getText() == null ? "" : txtP.getText().trim();

                if (sv.isEmpty() || st.isEmpty() || sp.isEmpty()) {
                    showAlert("Input error", "Please enter Vibration, Temperature and Pressure values.");
                    return;
                }

                double vibration = Double.parseDouble(sv);
                double temperature = Double.parseDouble(st);
                double pressure = Double.parseDouble(sp);

                // Validate input ranges
                if (vibration < 0.01 || vibration > 0.06) {
                    showAlert("Input Error", "Vibration must be between 0.01 and 0.06");
                    return;
                }
                if (temperature < 60 || temperature > 85) {
                    showAlert("Input Error", "Temperature must be between 60 and 85");
                    return;
                }
                if (pressure < 1.0 || pressure > 1.5) {
                    showAlert("Input Error", "Pressure must be between 1.0 and 1.5");
                    return;
                }

                JSONObject data = new JSONObject();
                data.put("vibration", vibration);
                data.put("temperature", temperature);
                data.put("pressure", pressure);

                URL url = URI.create("http://localhost:5000/predict").toURL();
                HttpURLConnection conn = (HttpURLConnection) url.openConnection();
                conn.setRequestMethod("POST");
                conn.setRequestProperty("Content-Type", "application/json");
                conn.setConnectTimeout(5000);
                conn.setDoOutput(true);

                OutputStream os = conn.getOutputStream();
                os.write(data.toString().getBytes());
                os.flush();
                os.close();

                int responseCode = conn.getResponseCode();
                if (responseCode != 200) {
                    BufferedReader errorReader = new BufferedReader(new InputStreamReader(conn.getErrorStream()));
                    StringBuilder errorResponse = new StringBuilder();
                    String line;
                    while ((line = errorReader.readLine()) != null) {
                        errorResponse.append(line);
                    }
                    errorReader.close();
                    JSONObject error = new JSONObject(errorResponse.toString());
                    showAlert("Prediction Error", error.optString("message", "Unknown error occurred"));
                    return;
                }

                BufferedReader br = new BufferedReader(new InputStreamReader(conn.getInputStream()));
                StringBuilder response = new StringBuilder();
                String line;
                while ((line = br.readLine()) != null)
                    response.append(line);
                br.close();

                JSONObject res = new JSONObject(response.toString());

                String status = (String) res.get("status");
                dataList.add(0, new Record(
                        res.get("vibration").toString(),
                        res.get("temperature").toString(),
                        res.get("pressure").toString(),
                        status));

                // Update stats
                if (status.contains("NORMAL")) {
                    normalCount++;
                } else {
                    faultCount++;
                }
                updateStats();

                // Show result
                if (status.contains("NORMAL")) {
                    resultLabel.setText("✅  PREDICTION: NORMAL — All sensors within safe range");
                    resultLabel.setStyle("-fx-text-fill: #34d399;");
                    resultBox.setStyle("-fx-border-color: rgba(52, 211, 153, 0.3);");
                } else {
                    resultLabel.setText("🚨  PREDICTION: FAULT DETECTED — Anomaly in sensor readings");
                    resultLabel.setStyle("-fx-text-fill: #f87171;");
                    resultBox.setStyle("-fx-border-color: rgba(248, 113, 113, 0.3);");
                }
                resultBox.setVisible(true);
                resultBox.setManaged(true);

                // Pulse animation on result
                FadeTransition ft = new FadeTransition(Duration.millis(250), resultBox);
                ft.setFromValue(0.0);
                ft.setToValue(1.0);
                ft.play();

                conn.disconnect();

            } catch (NumberFormatException ex) {
                showAlert("Input Error", "Please enter valid numerical values for all fields.");
            } catch (ConnectException ex) {
                showAlert("Connection Error", "Could not connect to the server. Please ensure the Python backend is running.");
            } catch (SocketTimeoutException ex) {
                showAlert("Timeout Error", "The connection to the server timed out. Please try again.");
            } catch (Exception ex) {
                ex.printStackTrace();
                showAlert("Error", "An unexpected error occurred: " + ex.getMessage());
            }
        });

        // View Database Button Action
        btnViewDB.setOnAction(e -> {
            try {
                URL url = URI.create("http://localhost:5000/getdata").toURL();
                HttpURLConnection conn = (HttpURLConnection) url.openConnection();
                conn.setRequestMethod("GET");
                conn.setConnectTimeout(5000);

                int responseCode = conn.getResponseCode();
                if (responseCode != 200) {
                    BufferedReader errorReader = new BufferedReader(new InputStreamReader(conn.getErrorStream()));
                    StringBuilder errorResponse = new StringBuilder();
                    String line;
                    while ((line = errorReader.readLine()) != null) {
                        errorResponse.append(line);
                    }
                    errorReader.close();
                    JSONObject error = new JSONObject(errorResponse.toString());
                    showAlert("Database Error", error.optString("message", "Unknown error occurred"));
                    return;
                }

                BufferedReader br = new BufferedReader(new InputStreamReader(conn.getInputStream()));
                StringBuilder response = new StringBuilder();
                String line;
                while ((line = br.readLine()) != null)
                    response.append(line);
                br.close();

                JSONArray arr = new JSONArray(response.toString());
                
                dataList.clear(); // clear previous data
                normalCount = 0;
                faultCount = 0;

                if (arr.length() == 0) {
                    updateStats();
                    showAlert("Info", "No records found in the database.");
                    return;
                }

                for (Object obj : arr) {
                    JSONObject rec = (JSONObject) obj;
                    String status = rec.get("status").toString();
                    dataList.add(new Record(
                            rec.get("vibration").toString(),
                            rec.get("temperature").toString(),
                            rec.get("pressure").toString(),
                            status
                    ));
                    if (status.contains("NORMAL")) {
                        normalCount++;
                    } else {
                        faultCount++;
                    }
                }
                updateStats();
                conn.disconnect();

            } catch (ConnectException ex) {
                showAlert("Connection Error", "Could not connect to the database server.\nPlease make sure the Python backend is running (python app.py)");
            } catch (SocketTimeoutException ex) {
                showAlert("Timeout Error", "The connection to the database server timed out.\nPlease try again.");
            } catch (IOException ex) {
                String message = ex.getMessage();
                if (message != null && message.contains("Connection refused")) {
                    showAlert("Connection Error", "Could not connect to the database server.\nPlease start the Python backend by running: python app.py");
                } else {
                    showAlert("Network Error", "Failed to communicate with the server: " + message);
                }
                ex.printStackTrace();
            } catch (Exception ex) {
                String message = ex.getMessage();
                if (message != null && message.contains("no such column")) {
                    showAlert("Database Error", "The database schema needs to be updated.\nPlease restart the Python backend server.");
                } else if (message != null && message.contains("Unexpected character")) {
                    showAlert("Response Error", "Invalid response from server.\nPlease restart the Python backend server.");
                } else {
                    showAlert("Error", "Cannot load database records: " + message);
                    ex.printStackTrace();
                }
            }
        });

        // ════════════════════════════════════════════════
        //  ASSEMBLE FULL LAYOUT
        // ════════════════════════════════════════════════
        VBox layout = new VBox(16, headerBar, inputBox, tableSection, statsBar);
        layout.setPadding(new Insets(20, 24, 20, 24));
        layout.getStyleClass().add("root");
        VBox.setVgrow(tableSection, Priority.ALWAYS);

        Scene scene = new Scene(layout, 780, 680);
        // load stylesheet (in same folder as .class or use absolute file: path)
        scene.getStylesheets().add("file:styles.css");
        stage.setScene(scene);
        stage.setMinWidth(640);
        stage.setMinHeight(520);
        stage.show();
    }

    private void updateStats() {
        int total = normalCount + faultCount;
        statTotal.setText(String.valueOf(total));
        statNormal.setText(String.valueOf(normalCount));
        statFault.setText(String.valueOf(faultCount));
        recordCountLabel.setText(dataList.size() + " record" + (dataList.size() != 1 ? "s" : ""));
    }

    private void showAlert(String title, String message) {
        Alert alert = new Alert(Alert.AlertType.ERROR);
        alert.setTitle(title);
        alert.setContentText(message);
        alert.showAndWait();
    }
}
