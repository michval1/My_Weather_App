package utb.fai.weather.model;

public class WeatherResponse {
    private double latitude;
    private double longitude;
    private double generationtime_ms;
    private int utc_offset_seconds;
    private String timezone;
    private String timezone_abbreviation;
    private double elevation;

    private Units current_units;
    private Current current;
    private Units hourly_units;
    private Hourly hourly;
    private Units daily_units;
    private Daily daily;

    // Getters
    public double getLatitude() { return latitude; }
    public double getLongitude() { return longitude; }
    public Current getCurrent() { return current; }
    public Hourly getHourly() { return hourly; }
    public Daily getDaily() { return daily; }
    public Units getCurrent_units() { return current_units; }
    public Units getHourly_units() { return hourly_units; }
    public Units getDaily_units() { return daily_units; }
    public String getTimezone() { return timezone; }
    public double getElevation() { return elevation; }
}