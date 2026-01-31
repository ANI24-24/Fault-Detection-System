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

public class FaultDetectionApp extends Application {

    private TableView<Record> table;
    private ObservableList<Record> dataList;

    public static void main(String[] args) {
        launch(args);
    }

    @Override
    @SuppressWarnings("deprecation")
    public void start(Stage stage) {
        stage.setTitle("AI Based Fault Detection System");

        // Create tooltips with normal ranges
        Tooltip vibrationTip = new Tooltip("Normal range: 0.01 - 0.06");
        Tooltip temperatureTip = new Tooltip("Normal range: 60 - 85");
        Tooltip pressureTip = new Tooltip("Normal range: 1.0 - 1.5");

        Label lblV = new Label("Vibration:");
        TextField txtV = new TextField();
        txtV.setPromptText("Enter 0.01 - 0.06");
        Tooltip.install(txtV, vibrationTip);

    Label lblT = new Label("Temperature:");
        TextField txtT = new TextField();
        txtT.setPromptText("Enter 60 - 85");
        Tooltip.install(txtT, temperatureTip);

    Label lblP = new Label("Pressure:");
        TextField txtP = new TextField();
        txtP.setPromptText("Enter 1.0 - 1.5");
        Tooltip.install(txtP, pressureTip);

    Button btnPredict = new Button("Predict Fault");
    Button btnViewDB = new Button("View Database");
    // style classes for buttons
    btnPredict.getStyleClass().add("accent-button");
    btnViewDB.getStyleClass().add("accent-button");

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
    // nicer table sizing and layout
    table.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY);
    colVib.setMinWidth(100);
    colTemp.setMinWidth(100);
    colPres.setMinWidth(100);
    colStat.setMinWidth(120);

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
                dataList.add(new Record(
                        res.get("vibration").toString(),
                        res.get("temperature").toString(),
                        res.get("pressure").toString(),
                        status));

                conn.disconnect();

            } catch (NumberFormatException e) {
                showAlert("Input Error", "Please enter valid numerical values for all fields.");
            } catch (ConnectException e) {
                showAlert("Connection Error", "Could not connect to the server. Please ensure the Python backend is running.");
            } catch (SocketTimeoutException e) {
                showAlert("Timeout Error", "The connection to the server timed out. Please try again.");
            } catch (Exception e) {
                e.printStackTrace();
                showAlert("Error", "An unexpected error occurred: " + e.getMessage());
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
                if (arr.length() == 0) {
                    showAlert("Info", "No records found in the database.");
                    return;
                }

                for (Object obj : arr) {
                    JSONObject rec = (JSONObject) obj;
                    dataList.add(new Record(
                            rec.get("vibration").toString(),
                            rec.get("temperature").toString(),
                            rec.get("pressure").toString(),
                            rec.get("status").toString()
                    ));
                }
                conn.disconnect();

            } catch (ConnectException e) {
                showAlert("Connection Error", "Could not connect to the database server.\nPlease make sure the Python backend is running (python app.py)");
            } catch (SocketTimeoutException e) {
                showAlert("Timeout Error", "The connection to the database server timed out.\nPlease try again.");
            } catch (IOException e) {
                String message = e.getMessage();
                if (message != null && message.contains("Connection refused")) {
                    showAlert("Connection Error", "Could not connect to the database server.\nPlease start the Python backend by running: python app.py");
                } else {
                    showAlert("Network Error", "Failed to communicate with the server: " + message);
                }
                e.printStackTrace();
            } catch (Exception e) {
                String message = e.getMessage();
                if (message != null && message.contains("no such column")) {
                    showAlert("Database Error", "The database schema needs to be updated.\nPlease restart the Python backend server.");
                } else if (message != null && message.contains("Unexpected character")) {
                    showAlert("Response Error", "Invalid response from server.\nPlease restart the Python backend server.");
                } else {
                    showAlert("Error", "Cannot load database records: " + message);
                    e.printStackTrace();
                }
            }
        });

    HBox buttonBox = new HBox(10, btnPredict, btnViewDB);
    buttonBox.setAlignment(Pos.CENTER);
    buttonBox.getStyleClass().add("button-box");

    VBox inputBox = new VBox(10, lblV, txtV, lblT, txtT, lblP, txtP, buttonBox);
    inputBox.setPadding(new Insets(15));
    inputBox.setAlignment(Pos.CENTER_LEFT);
    inputBox.getStyleClass().add("input-box");

    VBox layout = new VBox(20, inputBox, table);
    layout.setPadding(new Insets(20));
    layout.getStyleClass().add("root");

    Scene scene = new Scene(layout, 650, 450);
    // load stylesheet (in same folder as .class or use absolute file: path)
    scene.getStylesheets().add("file:styles.css");
    stage.setScene(scene);
        stage.show();
    }

    private void showAlert(String title, String message) {
        Alert alert = new Alert(Alert.AlertType.ERROR);
        alert.setTitle(title);
        alert.setContentText(message);
        alert.showAndWait();
    }
}
