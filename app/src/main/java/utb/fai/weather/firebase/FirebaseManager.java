package utb.fai.weather.firebase;

import android.util.Log;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;

public class FirebaseManager {
    private static final String TAG = "FirebaseManager";
    private final FirebaseAuth auth;

    public interface AuthCallback {
        void onSuccess(String userId);
        void onFailure(String error);
    }

    public FirebaseManager() {
        auth = FirebaseAuth.getInstance();
    }

    public void signInAnonymously(AuthCallback callback) {
        auth.signInAnonymously()
                .addOnSuccessListener(authResult -> {
                    String userId = authResult.getUser().getUid();
                    Log.d(TAG, "Anonymous sign in successful: " + userId);
                    callback.onSuccess(userId);
                })
                .addOnFailureListener(e -> {
                    Log.e(TAG, "Anonymous sign in failed", e);
                    callback.onFailure(e.getMessage());
                });
    }

    public void signInWithEmail(String email, String password, AuthCallback callback) {
        auth.signInWithEmailAndPassword(email, password)
                .addOnSuccessListener(authResult -> {
                    String userId = authResult.getUser().getUid();
                    Log.d(TAG, "Email sign in successful: " + userId);
                    callback.onSuccess(userId);
                })
                .addOnFailureListener(e -> {
                    Log.e(TAG, "Email sign in failed", e);
                    callback.onFailure(e.getMessage());
                });
    }

    public void createAccountWithEmail(String email, String password, AuthCallback callback) {
        auth.createUserWithEmailAndPassword(email, password)
                .addOnSuccessListener(authResult -> {
                    String userId = authResult.getUser().getUid();
                    Log.d(TAG, "Account created: " + userId);
                    callback.onSuccess(userId);
                })
                .addOnFailureListener(e -> {
                    Log.e(TAG, "Account creation failed", e);
                    callback.onFailure(e.getMessage());
                });
    }

    public void signOut() {
        auth.signOut();
        Log.d(TAG, "User signed out");
    }

    public FirebaseUser getCurrentUser() {
        return auth.getCurrentUser();
    }

    public String getCurrentUserId() {
        FirebaseUser user = getCurrentUser();
        return user != null ? user.getUid() : null;
    }

    public boolean isAnonymous() {
        FirebaseUser user = getCurrentUser();
        return user != null && user.isAnonymous();
    }
}