package utb.fai.weather.network;

import android.util.Log;
import com.google.gson.Gson;
import java.io.IOException;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.Response;
import utb.fai.weather.model.WeatherResponse;

public class WeatherFetcher {
    private static final String TAG = "WeatherFetcher";
    private static final OkHttpClient client = new OkHttpClient();

    public static WeatherResponse fetchWeather(double lat, double lon) {
        System.out.println("\nLONG: " + lon + "\n" + "LAT: " + lat + "\n");

        String url = "https://api.open-meteo.com/v1/forecast?latitude=" + lat +
                "&longitude=" + lon +
                "&daily=temperature_2m_max,temperature_2m_min,sunrise,sunset" +
                "&hourly=temperature_2m,rain,showers,snowfall" +
                "&current=wind_speed_10m,wind_direction_10m,temperature_2m,relative_humidity_2m,rain,showers,snowfall,surface_pressure,cloud_cover" +
                "&timezone=auto&forecast_days=1";

        Request request = new Request.Builder().url(url).build();

        try (Response response = client.newCall(request).execute()) {
            if (!response.isSuccessful()) {
                Log.e(TAG, "Request failed: " + response);
                return null;
            }



            String json = response.body().string();
            System.out.println(json);
            return new Gson().fromJson(json, WeatherResponse.class);
        } catch (IOException e) {
            Log.e(TAG, "Network error", e);
            return null;
        }
    }
}
