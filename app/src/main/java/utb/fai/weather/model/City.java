package utb.fai.weather.model;

public class City {
    private String cityName;
    private double lat;
    private double lon;
    private String userId;
    private long timestamp;

    public City() {
    }

    public City(String cityName, double lat, double lon, String userId) {
        this.cityName = cityName;
        this.lat = lat;
        this.lon = lon;
        this.userId = userId;
        this.timestamp = System.currentTimeMillis();
    }

    // Getters and setters
    public String getCityName() { return cityName; }
    public void setCityName(String cityName) { this.cityName = cityName; }

    public double getLat() { return lat; }
    public void setLat(double lat) { this.lat = lat; }

    public double getLon() { return lon; }
    public void setLon(double lon) { this.lon = lon; }

    public String getUserId() { return userId; }
    public void setUserId(String userId) { this.userId = userId; }

    public long getTimestamp() { return timestamp; }
    public void setTimestamp(long timestamp) { this.timestamp = timestamp; }

    @Override
    public String toString() {
        return cityName;
    }
}