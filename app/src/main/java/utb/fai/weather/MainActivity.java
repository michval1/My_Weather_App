package utb.fai.weather;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;

import android.Manifest;
import android.content.Context;
import android.content.pm.PackageManager;
import android.graphics.Color;
import android.graphics.drawable.ColorDrawable;
import android.os.Bundle;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.ListView;
import android.widget.TextView;
import android.widget.Toast;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

import utb.fai.weather.firebase.FirebaseManager;
import utb.fai.weather.firebase.SavedCitiesManager;
import utb.fai.weather.model.City;
import utb.fai.weather.model.WeatherResponse;
import utb.fai.weather.network.CitySearchService;
import utb.fai.weather.network.LocationProvider;
import utb.fai.weather.network.WeatherFetcher;
import utb.fai.weather.ui.WeatherDisplayHelper;

public class MainActivity extends AppCompatActivity {
    private static final String TAG = "MainActivity";
    private static final int LOCATION_PERMISSION_REQUEST = 100;

    private final ExecutorService executor = Executors.newSingleThreadExecutor();
    private WeatherDisplayHelper displayHelper;
    private FirebaseManager firebaseManager;
    private SavedCitiesManager citiesManager;
    private CitySearchService searchService;

    private TextView tvCurrentCity;

    private final List<City> savedCities = new ArrayList<>();
    private ArrayAdapter<City> citiesAdapter;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        firebaseManager = new FirebaseManager();
        citiesManager = new SavedCitiesManager();
        searchService = new CitySearchService();

        displayHelper = new WeatherDisplayHelper(
                findViewById(R.id.tvTemperature),
                findViewById(R.id.tvHumidity),
                findViewById(R.id.tvWindSpeed),
                findViewById(R.id.ivWindDirection),
                findViewById(R.id.tvPressure),
                findViewById(R.id.tvMax),
                findViewById(R.id.tvMin),
                findViewById(R.id.tvSunInfo1),
                findViewById(R.id.tvSunInfo0),
                findViewById(R.id.ivSunInfo1),
                findViewById(R.id.ivSunInfo0),
                findViewById(R.id.temperatureChart),
                findViewById(R.id.precipitationChart)
        );


        tvCurrentCity = findViewById(R.id.tvCurrentCity);

        citiesAdapter = new ArrayAdapter<>(this, android.R.layout.simple_spinner_item, savedCities);
        citiesAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);

        tvCurrentCity.setOnClickListener(v -> {
            requestLocationPermission();
            showAllSavedCities();
        });

        if (firebaseManager.getCurrentUser() == null) {
            firebaseManager.signInAnonymously(new FirebaseManager.AuthCallback() {
                @Override
                public void onSuccess(String userId) {
                    Log.d(TAG, "Authenticated as: " + userId);
                    loadSavedCities();
                    requestLocationPermission();
                }

                @Override
                public void onFailure(String error) {
                    Toast.makeText(MainActivity.this, "Auth failed: " + error, Toast.LENGTH_SHORT).show();
                }
            });
        } else {
            loadSavedCities();
            requestLocationPermission();
        }
    }

    private String extractCityName(String fullName) {
        if (fullName == null) return "";
        int commaIndex = fullName.indexOf(',');
        return commaIndex > 0 ? fullName.substring(0, commaIndex).trim() : fullName;
    }

    private void saveAndLoadCity(City city) {
        String userId = firebaseManager.getCurrentUserId();
        city.setUserId(userId);

        // Extract only the city name without state/country
        String cleanCityName = extractCityName(city.getCityName());
        city.setCityName(cleanCityName);

        Log.d(TAG, "Saving city: " + city.getCityName() + " for user: " + userId);

        citiesManager.saveCity(city, new SavedCitiesManager.SaveCallback() {
            @Override
            public void onSuccess() {
                Log.d(TAG, "City saved successfully: " + city.getCityName());
                runOnUiThread(() -> {
                    Toast.makeText(MainActivity.this, "City saved", Toast.LENGTH_SHORT).show();

                    // Add to local list immediately
                    savedCities.add(0, city);
                    citiesAdapter.notifyDataSetChanged();
                    Log.d(TAG, "Added to savedCities. New size: " + savedCities.size());

                    // Also reload from Firestore to ensure sync
                    loadSavedCities();

                    // Load weather for this city
                    fetchWeatherForCity(city);
                });
            }

            @Override
            public void onFailure(String error) {
                Log.e(TAG, "Failed to save city: " + error);
                runOnUiThread(() -> {
                    Toast.makeText(MainActivity.this, "Failed to save city", Toast.LENGTH_SHORT).show();
                });
            }
        });
    }

    private void loadSavedCities() {
        String userId = firebaseManager.getCurrentUserId();
        if (userId == null) {
            Log.e(TAG, "Cannot load cities: userId is null");
            return;
        }

        Log.d(TAG, "Loading saved cities for user: " + userId);

        citiesManager.getUserCities(userId, new SavedCitiesManager.CitiesCallback() {
            @Override
            public void onSuccess(List<City> cities) {
                runOnUiThread(() -> {
                    savedCities.clear();
                    savedCities.addAll(cities);
                    citiesAdapter.notifyDataSetChanged();

                    Log.d(TAG, "savedCities list now contains " + savedCities.size() + " cities");

                    // Print loaded cities to log
                    if (!savedCities.isEmpty()) {
                        Log.d(TAG, "Loaded cities:");
                        for (int i = 0; i < savedCities.size(); i++) {
                            City c = savedCities.get(i);
                            Log.d(TAG, String.format("  [%d] %s (%.4f, %.4f)",
                                    i + 1, c.getCityName(), c.getLat(), c.getLon()));
                        }
                    }
                });
            }

            @Override
            public void onFailure(String error) {
                Log.e(TAG, "Failed to load cities: " + error);
                runOnUiThread(() -> {
                    Toast.makeText(MainActivity.this, "Failed to load saved cities", Toast.LENGTH_SHORT).show();
                });
            }
        });
    }

    AlertDialog dialogShowAllSavedCities;
    AlertDialog dialogShowSearchedCities;
    private void showAllSavedCities() {
        Log.d(TAG, "showAllSavedCities() called - savedCities.size() = " + savedCities.size());

        // Print to logcat for debugging
        Log.d(TAG, "========== SAVED CITIES LIST ==========");
        for (int i = 0; i < savedCities.size(); i++) {
            City city = savedCities.get(i);
            Log.d(TAG, String.format("[%d] %s (%.4f, %.4f)",
                    i + 1, city.getCityName(), city.getLat(), city.getLon()));
        }
        Log.d(TAG, "=======================================");

        // Create dialog with custom layout
        AlertDialog.Builder builder = new AlertDialog.Builder(this);
        View dialogView = getLayoutInflater().inflate(R.layout.dialog_saved_cities, null);
        builder.setView(dialogView);

        dialogShowAllSavedCities = builder.create();

        ListView lvSavedCities = dialogView.findViewById(R.id.lvSavedCities);

        CityListAdapter adapter = new CityListAdapter(this, savedCities, dialogShowAllSavedCities);

        lvSavedCities.setAdapter(adapter);

        // Handle city item clicks - load weather for that city
        lvSavedCities.setOnItemClickListener((parent, view, position, id) -> {
            City city = savedCities.get(position);
            Toast.makeText(MainActivity.this, "Loading weather for " + city.getCityName(), Toast.LENGTH_SHORT).show();
            fetchWeatherForCity(city);
            dialogShowAllSavedCities.dismiss();
        });
        dialogView.findViewById(R.id.btnAdd).setOnClickListener(v -> showSearchedCities());

        // Close button
        dialogView.findViewById(R.id.btnClose).setOnClickListener(v -> dialogShowAllSavedCities.dismiss());

        dialogShowAllSavedCities.getWindow().setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
        dialogShowAllSavedCities.show();
    }
    private void showSearchedCities() {
        LayoutInflater inflater = LayoutInflater.from(this);
        View dialogView = inflater.inflate(R.layout.dialog_search_results, null);

        EditText etSearchCity = dialogView.findViewById(R.id.etSearchCity);
        Button btnSearchCity = dialogView.findViewById(R.id.btnSearchCity);
        ListView lvSearch = dialogView.findViewById(R.id.lvSearchResults);
        TextView tvCount = dialogView.findViewById(R.id.tvSearchCount);
        Button btnCancel = dialogView.findViewById(R.id.btnCancelSearch);

        dialogShowSearchedCities = new AlertDialog.Builder(this).setView(dialogView).create();

        // 🔥 IMPORTANT: Allows rounded corners to appear
        dialogShowSearchedCities.getWindow().setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
        dialogShowSearchedCities.show();

        List<City> results = new ArrayList<>();
        ArrayAdapter<String> adapter = new ArrayAdapter<>(this, android.R.layout.simple_list_item_1);
        lvSearch.setAdapter(adapter);

        // Search button click
        btnSearchCity.setOnClickListener(v -> {
            String query = etSearchCity.getText().toString().trim();
            if (query.isEmpty()) {
                Toast.makeText(this, "Enter a city", Toast.LENGTH_SHORT).show();
                return;
            }

            searchService.searchCity(query, new CitySearchService.SearchCallback() {
                @Override
                public void onResults(List<City> cities) {
                    runOnUiThread(() -> {
                        results.clear();
                        results.addAll(cities);

                        adapter.clear();
                        for (City c : cities)
                            adapter.add(extractCityName(c.getCityName()));

                        tvCount.setText("Found: " + cities.size() + " cities");
                    });
                }

                @Override
                public void onFailure(String error) {
                    runOnUiThread(() -> Toast.makeText(MainActivity.this, "Search failed", Toast.LENGTH_SHORT).show());
                }
            });
        });

        // On city selected
        lvSearch.setOnItemClickListener((parent, view, position, id) -> {
            City selected = results.get(position);
            String cleanName = extractCityName(selected.getCityName());

            tvCurrentCity.setText(cleanName);
            saveAndLoadCity(selected);

            dialogShowSearchedCities.dismiss();
            dialogShowAllSavedCities.dismiss();
        });

        btnCancel.setOnClickListener(v -> dialogShowSearchedCities.dismiss());
    }


    /**

     Custom Adapter for displaying cities in ListView

    ---------------------------------------------------------------------------------*/
    private class CityListAdapter extends ArrayAdapter<City> {
        private final Context context;
        private final List<City> cities;
        private final AlertDialog parentDialog;

        public CityListAdapter(Context context, List<City> cities, AlertDialog parentDialog) {
            super(context, R.layout.list_item_city, cities);
            this.context = context;
            this.cities = cities;
            this.parentDialog = parentDialog;
        }

        @Override
        public View getView(int position, View convertView, ViewGroup parent) {
            if (convertView == null) {
                LayoutInflater inflater = LayoutInflater.from(context);
                convertView = inflater.inflate(R.layout.list_item_city, parent, false);
            }

            City city = cities.get(position);

            TextView tvCityName = convertView.findViewById(R.id.tvCityName);
            ImageView ivDeleteCity = convertView.findViewById(R.id.ivDeleteCity);

            tvCityName.setText(city.getCityName());

            // Make the entire row clickable - Load weather for this city
            convertView.setOnClickListener(v -> {
                Toast.makeText(context, "Loading weather for " + city.getCityName(), Toast.LENGTH_SHORT).show();
                Log.d(TAG, "Item clicked: " + city.getCityName() + " at position " + position);
                runOnUiThread(() -> tvCurrentCity.setText(city.getCityName()));

                fetchWeatherForCity(city);
                parentDialog.dismiss();
            });

            ivDeleteCity.setOnClickListener(v -> {
                v.setPressed(true);

                new AlertDialog.Builder(context)
                        .setTitle("Delete City")
                        .setMessage("Delete " + city.getCityName() + "?")
                        .setPositiveButton("Yes", (dialog, which) -> {
                            deleteCity(city, position);
                        })
                        .setNegativeButton("No", null)
                        .show();
            });

            return convertView;
        }

        private void deleteCity(City city, int position) {
            String userId = firebaseManager.getCurrentUserId();
            if (userId == null) return;

            citiesManager.deleteCity(city.getCityName(), userId, new SavedCitiesManager.SaveCallback() {
                @Override
                public void onSuccess() {
                    runOnUiThread(() -> {
                        cities.remove(position);
                        savedCities.remove(city);
                        notifyDataSetChanged();
                        citiesAdapter.notifyDataSetChanged();
                    });
                }

                @Override
                public void onFailure(String error) {}
            });
        }
    }

    private void fetchWeatherForCity(City city) {
        fetchWeather(city.getLat(), city.getLon(), city.getCityName());
    }

    private void requestLocationPermission() {
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION)
                != PackageManager.PERMISSION_GRANTED) {
            ActivityCompat.requestPermissions(this,
                    new String[]{Manifest.permission.ACCESS_FINE_LOCATION},
                    LOCATION_PERMISSION_REQUEST);
        } else {
            fetchCurrentLocationWeather();
        }
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, String[] permissions, int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);

        if (requestCode == LOCATION_PERMISSION_REQUEST) {
            if (grantResults.length > 0 && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
                fetchCurrentLocationWeather();
            } else {
                Toast.makeText(this, "Using IP location", Toast.LENGTH_SHORT).show();
                fetchCurrentLocationWeather();
            }
        }
    }

    private void fetchCurrentLocationWeather() {
        LocationProvider locationProvider = new LocationProvider(this);

        locationProvider.getUserLocation((lat, lon, city) -> {
            Log.d(TAG, "Location: " + city);
            runOnUiThread(() -> tvCurrentCity.setText(city));
            fetchWeather(lat, lon, city);
        });
    }

    private void fetchWeather(double lat, double lon, String cityName) {
        runOnUiThread(() -> Toast.makeText(this, "Loading weather...", Toast.LENGTH_SHORT).show());

        executor.execute(() -> {
            WeatherResponse weather = WeatherFetcher.fetchWeather(lat, lon);

            runOnUiThread(() -> {
                if (weather != null) {
                    displayHelper.displayWeather(weather);
                    Toast.makeText(this, "Weather loaded!", Toast.LENGTH_SHORT).show();
                } else {
                    Toast.makeText(this, "Failed to fetch weather", Toast.LENGTH_SHORT).show();
                }
            });
        });
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        executor.shutdown();
    }
}