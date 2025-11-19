package utb.fai.weather.network;

import android.util.Log;
import androidx.annotation.NonNull;

import org.json.JSONArray;
import org.json.JSONObject;

import okhttp3.Call;
import okhttp3.Callback;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.Response;

import java.io.IOException;

public class GeocodingService {
    private static final String TAG = "GeocodingService";
    private final OkHttpClient client = new OkHttpClient();

    public interface GeocodingCallback {
        void onCityFound(String cityName);
        void onFailure();
    }

    public void getCityName(double lat, double lon, GeocodingCallback callback) {
        // Using Nominatim (OpenStreetMap) reverse geocoding - free, no API key needed
        String url = String.format("https://nominatim.openstreetmap.org/reverse?lat=%.6f&lon=%.6f&format=json", lat, lon);

        Request request = new Request.Builder()
                .url(url)
                .header("User-Agent", "WeatherApp/1.0")
                .build();

        client.newCall(request).enqueue(new Callback() {
            @Override
            public void onFailure(@NonNull Call call, @NonNull IOException e) {
                Log.e(TAG, "Geocoding failed: " + e.getMessage());
                callback.onFailure();
            }

            @Override
            public void onResponse(@NonNull Call call, @NonNull Response response) {
                try {
                    if (response.isSuccessful() && response.body() != null) {
                        String body = response.body().string();
                        JSONObject obj = new JSONObject(body);

                        JSONObject address = obj.getJSONObject("address");

                        String city = address.optString("city",
                                address.optString("town",
                                        address.optString("village", "")));
                        String state = address.optString("state", "");
                        String country = address.optString("country", "");

                        String locationName = city.isEmpty() ? "Unknown" : city;
                        if (!state.isEmpty() && !state.equals(city)) {
                            locationName += ", " + state;
                        }
                        if (!country.isEmpty()) {
                            locationName += ", " + country;
                        }

                        Log.d(TAG, "Geocoded location: " + locationName);
                        callback.onCityFound(locationName);
                    } else {
                        Log.e(TAG, "Geocoding unsuccessful: " + response.code());
                        callback.onFailure();
                    }
                } catch (Exception e) {
                    Log.e(TAG, "Parse error: " + e.getMessage());
                    callback.onFailure();
                }
            }
        });
    }
}