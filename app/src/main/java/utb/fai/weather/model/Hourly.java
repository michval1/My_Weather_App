package utb.fai.weather.model;

import java.util.List;

public class Hourly {
    private List<String> time;
    private List<Double> temperature_2m;
    private List<Double> rain;
    private List<Double> showers;
    private List<Double> snowfall;

    public List<String> getTime() { return time; }
    public List<Double> getTemperature_2m() { return temperature_2m; }
    public List<Double> getRain() { return rain; }
    public List<Double> getShowers() { return showers; }
    public List<Double> getSnowfall() { return snowfall; }
}
