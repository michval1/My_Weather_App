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
import java.util.ArrayList;
import java.util.List;
import utb.fai.weather.model.City;

public class CitySearchService {
    private static final String TAG = "CitySearchService";
    private final OkHttpClient client = new OkHttpClient();

    public interface SearchCallback {
        void onResults(List<City> cities);
        void onFailure(String error);
    }

    public void searchCity(String cityName, SearchCallback callback) {
        String url = String.format("https://nominatim.openstreetmap.org/search?city=%s&format=json&limit=5",
                cityName.replace(" ", "+"));

        Request request = new Request.Builder()
                .url(url)
                .header("User-Agent", "WeatherApp/1.0")
                .build();

        client.newCall(request).enqueue(new Callback() {
            @Override
            public void onFailure(@NonNull Call call, @NonNull IOException e) {
                Log.e(TAG, "Search failed: " + e.getMessage());
                callback.onFailure(e.getMessage());
            }

            @Override
            public void onResponse(@NonNull Call call, @NonNull Response response) {
                try {
                    if (response.isSuccessful() && response.body() != null) {
                        String body = response.body().string();
                        JSONArray results = new JSONArray(body);
                        List<City> cities = new ArrayList<>();

                        for (int i = 0; i < results.length(); i++) {
                            JSONObject result = results.getJSONObject(i);
                            String displayName = result.getString("display_name");
                            double lat = result.getDouble("lat");
                            double lon = result.getDouble("lon");

                            City city = new City(displayName, lat, lon, null);
                            cities.add(city);
                        }

                        callback.onResults(cities);
                    } else {
                        callback.onFailure("Search unsuccessful");
                    }
                } catch (Exception e) {
                    Log.e(TAG, "Parse error", e);
                    callback.onFailure(e.getMessage());
                }
            }
        });
    }
}