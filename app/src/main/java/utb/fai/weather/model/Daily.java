package utb.fai.weather.model;

import java.util.List;

public class Daily {
    private List<String> time;
    private List<Double> temperature_2m_max;
    private List<Double> temperature_2m_min;
    private List<String> sunrise;
    private List<String> sunset;

    public List<String> getSunrise() { return sunrise; }
    public List<String> getSunset() { return sunset; }
    public List<String> getTime() { return time; }
    public List<Double> getTemperature_2m_max() { return temperature_2m_max; }
    public List<Double> getTemperature_2m_min() { return temperature_2m_min; }
}
