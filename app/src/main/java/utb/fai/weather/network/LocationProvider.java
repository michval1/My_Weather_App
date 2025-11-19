package utb.fai.weather.network;

import android.Manifest;
import android.content.Context;
import android.content.pm.PackageManager;
import android.os.Handler;
import android.os.Looper;
import android.util.Log;
import androidx.annotation.NonNull;
import androidx.core.app.ActivityCompat;

import com.google.android.gms.location.FusedLocationProviderClient;
import com.google.android.gms.location.LocationServices;

import org.json.JSONObject;

import okhttp3.Call;
import okhttp3.Callback;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.Response;

import java.io.IOException;

public class LocationProvider {
    private static final String TAG = "LocationProvider";
    private final Context context;
    private final FusedLocationProviderClient fusedLocationClient;
    private final OkHttpClient client = new OkHttpClient();
    private final GeocodingService geocodingService;
    private final Handler mainHandler = new Handler(Looper.getMainLooper());

    public interface LocationCallback {
        void onLocationReady(double latitude, double longitude, String city);
    }

    public LocationProvider(Context context) {
        this.context = context;
        fusedLocationClient = LocationServices.getFusedLocationProviderClient(context);
        geocodingService = new GeocodingService();
    }

    public void getUserLocation(LocationCallback callback) {
        if (ActivityCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION)
                != PackageManager.PERMISSION_GRANTED &&
                ActivityCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION)
                        != PackageManager.PERMISSION_GRANTED) {
            Log.w(TAG, "No location permission, falling back to IP");
            fetchLocationFromIP(callback);
            return;
        }

        fusedLocationClient.getLastLocation()
                .addOnSuccessListener(location -> {
                    if (location != null) {
                        double lat = location.getLatitude();
                        double lon = location.getLongitude();
                        Log.d(TAG, "GPS location: " + lat + ", " + lon);

                        // Get city name from coordinates
                        geocodingService.getCityName(lat, lon, new GeocodingService.GeocodingCallback() {
                            @Override
                            public void onCityFound(String cityName) {
                                Log.d(TAG, "GPS location with city: " + cityName);
                                callback.onLocationReady(lat, lon, cityName);
                            }

                            @Override
                            public void onFailure() {
                                Log.w(TAG, "Geocoding failed, using coordinates only");
                                callback.onLocationReady(lat, lon, "GPS Location");
                            }
                        });
                    } else {
                        Log.w(TAG, "Location null, using IP fallback");
                        fetchLocationFromIP(callback);
                    }
                })
                .addOnFailureListener(e -> {
                    Log.e(TAG, "GPS failed: " + e.getMessage());
                    fetchLocationFromIP(callback);
                });
    }

    private void fetchLocationFromIP(LocationCallback callback) {
        Log.d(TAG, "Fetching location from IP...");
        String url = "https://ipwhois.app/json/";
        Request request = new Request.Builder().url(url).build();

        client.newCall(request).enqueue(new Callback() {
            @Override
            public void onFailure(@NonNull Call call, @NonNull IOException e) {
                Log.e(TAG, "IP location failed: " + e.getMessage());
            }

            @Override
            public void onResponse(@NonNull Call call, @NonNull Response response) {
                try {
                    if (response.isSuccessful() && response.body() != null) {
                        String body = response.body().string();
                        Log.d(TAG, "IP API response: " + body);

                        JSONObject obj = new JSONObject(body);
                        double lat = obj.getDouble("latitude");
                        double lon = obj.getDouble("longitude");

                        String city = obj.optString("city", "Unknown");
                        String region = obj.optString("region", "");
                        String country = obj.optString("country", "");

                        String locationName = city;
                        if (!region.isEmpty()) {
                            locationName += ", " + region;
                        }
                        if (!country.isEmpty()) {
                            locationName += ", " + country;
                        }

                        Log.d(TAG, "IP location: " + locationName + " (" + lat + ", " + lon + ")");
                        callback.onLocationReady(lat, lon, locationName);
                    } else {
                        Log.e(TAG, "IP API unsuccessful: " + response.code());
                    }
                } catch (Exception e) {
                    Log.e(TAG, "Parse error: " + e.getMessage());
                    e.printStackTrace();
                }
            }
        });
    }
}