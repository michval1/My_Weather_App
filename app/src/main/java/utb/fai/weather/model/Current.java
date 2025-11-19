package utb.fai.weather.model;

public class Current {
    private String time;
    private int interval;
    private double wind_speed_10m;
    private int wind_direction_10m;
    private double temperature_2m;
    private int relative_humidity_2m;
    private double rain;
    private double showers;
    private double snowfall;
    private double surface_pressure;
    private int cloud_cover;

    // Getters
    public double getWind_speed_10m() { return wind_speed_10m; }
    public int getWind_direction_10m() { return wind_direction_10m; }
    public double getTemperature_2m() { return temperature_2m; }
    public int getRelative_humidity_2m() { return relative_humidity_2m; }
    public double getSurface_pressure() { return surface_pressure; }
    public int getCloud_cover() { return cloud_cover; }
    public String getTime() { return time; }
    public int getInterval() { return interval; }
    public double getRain() { return rain; }
    public double getShowers() { return showers; }
    public double getSnowfall() { return snowfall; }
}
