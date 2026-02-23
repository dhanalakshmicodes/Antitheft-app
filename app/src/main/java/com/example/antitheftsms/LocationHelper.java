package com.example.antitheftsms;

import android.content.Context;
import android.location.Location;

import com.google.android.gms.location.FusedLocationProviderClient;
import com.google.android.gms.location.LocationServices;

public class LocationHelper {

    public interface LocationCallback {
        void onLocationResult(Location location);
    }

    public static void getLastLocation(Context context, LocationCallback callback) {

        FusedLocationProviderClient client =
                LocationServices.getFusedLocationProviderClient(context);

        try {
            client.getLastLocation()
                    .addOnSuccessListener(callback::onLocationResult);
        } catch (SecurityException e) {
            callback.onLocationResult(null);
        }
    }
}
