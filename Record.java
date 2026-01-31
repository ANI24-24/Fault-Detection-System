import javafx.beans.property.SimpleStringProperty;
import javafx.beans.property.StringProperty;

public class Record {
    private final StringProperty vibration;
    private final StringProperty temperature;
    private final StringProperty pressure;
    private final StringProperty status;

    public Record(String vibration, String temperature, String pressure, String status) {
        this.vibration = new SimpleStringProperty(vibration);
        this.temperature = new SimpleStringProperty(temperature);
        this.pressure = new SimpleStringProperty(pressure);
        this.status = new SimpleStringProperty(status);
    }

    // property getters used by TableColumn cellValueFactory
    public StringProperty vibrationProperty() { return vibration; }
    public StringProperty temperatureProperty() { return temperature; }
    public StringProperty pressureProperty() { return pressure; }
    public StringProperty statusProperty() { return status; }

    // optional conventional getters/setters
    public String getVibration() { return vibration.get(); }
    public void setVibration(String v) { vibration.set(v); }

    public String getTemperature() { return temperature.get(); }
    public void setTemperature(String t) { temperature.set(t); }

    public String getPressure() { return pressure.get(); }
    public void setPressure(String p) { pressure.set(p); }

    public String getStatus() { return status.get(); }
    public void setStatus(String s) { status.set(s); }
}
