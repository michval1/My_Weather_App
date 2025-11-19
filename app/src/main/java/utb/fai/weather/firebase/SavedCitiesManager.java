package utb.fai.weather.firebase;

import android.util.Log;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.QueryDocumentSnapshot;
import java.util.ArrayList;
import java.util.List;
import utb.fai.weather.model.City;

public class SavedCitiesManager {
    private static final String TAG = "SavedCitiesManager";
    private static final String COLLECTION_CITIES = "cities";
    private final FirebaseFirestore db;

    public interface CitiesCallback {
        void onSuccess(List<City> cities);
        void onFailure(String error);
    }

    public interface SaveCallback {
        void onSuccess();
        void onFailure(String error);
    }

    public SavedCitiesManager() {
        db = FirebaseFirestore.getInstance();
    }

    public void saveCity(City city, SaveCallback callback) {
        db.collection(COLLECTION_CITIES)
                .add(city)
                .addOnSuccessListener(documentReference -> {
                    Log.d(TAG, "City saved: " + city.getCityName());
                    callback.onSuccess();
                })
                .addOnFailureListener(e -> {
                    Log.e(TAG, "Failed to save city", e);
                    callback.onFailure(e.getMessage());
                });
    }

    public void getUserCities(String userId, CitiesCallback callback) {
        db.collection(COLLECTION_CITIES)
                .whereEqualTo("userId", userId)
                // Removed orderBy to avoid needing Firestore index
                // Cities will come in random order, but will still work
                .get()
                .addOnSuccessListener(queryDocumentSnapshots -> {
                    List<City> cities = new ArrayList<>();
                    for (QueryDocumentSnapshot document : queryDocumentSnapshots) {
                        City city = document.toObject(City.class);
                        cities.add(city);
                    }

                    // Sort by timestamp manually (newest first)
                    cities.sort((c1, c2) -> Long.compare(c2.getTimestamp(), c1.getTimestamp()));

                    Log.d(TAG, "Retrieved " + cities.size() + " cities");
                    callback.onSuccess(cities);
                })
                .addOnFailureListener(e -> {
                    Log.e(TAG, "Failed to retrieve cities", e);
                    callback.onFailure(e.getMessage());
                });
    }

    public void deleteCity(String cityName, String userId, SaveCallback callback) {
        db.collection(COLLECTION_CITIES)
                .whereEqualTo("userId", userId)
                .whereEqualTo("cityName", cityName)
                .get()
                .addOnSuccessListener(queryDocumentSnapshots -> {
                    for (QueryDocumentSnapshot document : queryDocumentSnapshots) {
                        document.getReference().delete();
                    }
                    callback.onSuccess();
                })
                .addOnFailureListener(e -> callback.onFailure(e.getMessage()));
    }
}