/*
 * SPDX-License-Identifier: GPL-3.0-or-later
 */
package org.schabi.newpipe.util;

import android.Manifest;
import android.content.Context;
import android.content.pm.PackageManager;
import android.location.Address;
import android.location.Geocoder;
import android.location.Location;
import android.location.LocationListener;
import android.location.LocationManager;
import android.os.Handler;
import android.os.Looper;

import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;

import java.util.List;
import java.util.Locale;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.function.Consumer;

import io.reactivex.rxjava3.android.schedulers.AndroidSchedulers;
import io.reactivex.rxjava3.core.Single;
import io.reactivex.rxjava3.schedulers.Schedulers;

/**
 * Resolves a city-level locality from foreground approximate location.
 * Only the resolved locality is used for the video search; coordinates are not persisted.
 */
public final class HomeFeedLocationHelper {
    private static final long LOCATION_TIMEOUT_MS = 12_000L;

    private HomeFeedLocationHelper() { }

    public static boolean hasPermission(@NonNull final Context context) {
        return ContextCompat.checkSelfPermission(context,
                Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED;
    }

    public static void resolveLocality(@NonNull final Context context,
                                       @NonNull final Consumer<String> callback) {
        if (!hasPermission(context)) {
            callback.accept(null);
            return;
        }

        final LocationManager locationManager =
                (LocationManager) context.getSystemService(Context.LOCATION_SERVICE);
        if (locationManager == null) {
            callback.accept(null);
            return;
        }

        final String provider;
        try {
            if (locationManager.isProviderEnabled(LocationManager.NETWORK_PROVIDER)) {
                provider = LocationManager.NETWORK_PROVIDER;
            } else if (locationManager.isProviderEnabled(LocationManager.GPS_PROVIDER)) {
                provider = LocationManager.GPS_PROVIDER;
            } else {
                callback.accept(null);
                return;
            }
        } catch (final SecurityException exception) {
            callback.accept(null);
            return;
        }
        final AtomicBoolean completed = new AtomicBoolean(false);
        final Handler handler = new Handler(Looper.getMainLooper());

        final LocationListener[] listenerHolder = new LocationListener[1];
        final Runnable timeout = () -> {
            if (completed.compareAndSet(false, true)) {
                try {
                    if (listenerHolder[0] != null) {
                        locationManager.removeUpdates(listenerHolder[0]);
                    }
                } catch (final SecurityException ignored) {
                    // Permission may have been revoked while the request was active.
                }
                callback.accept(null);
            }
        };

        listenerHolder[0] = new LocationListener() {
            @Override
            public void onLocationChanged(@NonNull final Location location) {
                if (completed.compareAndSet(false, true)) {
                    handler.removeCallbacks(timeout);
                    locationManager.removeUpdates(this);
                    resolveAddress(context, location, callback);
                }
            }

            @Override
            public void onProviderEnabled(@NonNull final String providerName) { }

            @Override
            public void onProviderDisabled(@NonNull final String providerName) { }

            @Override
            public void onStatusChanged(final String providerName, final int status,
                                        final android.os.Bundle extras) { }
        };

        try {
            final Location lastKnown = locationManager.getLastKnownLocation(provider);
            if (lastKnown != null) {
                completed.set(true);
                resolveAddress(context, lastKnown, callback);
                return;
            }
            locationManager.requestSingleUpdate(provider, listenerHolder[0],
                    Looper.getMainLooper());
            handler.postDelayed(timeout, LOCATION_TIMEOUT_MS);
        } catch (final SecurityException | IllegalArgumentException exception) {
            callback.accept(null);
        }
    }

    private static void resolveAddress(@NonNull final Context context,
                                       @NonNull final Location location,
                                       @NonNull final Consumer<String> callback) {
        Single.fromCallable(() -> {
            if (!Geocoder.isPresent()) {
                return null;
            }
            final Geocoder geocoder = new Geocoder(context, Locale.getDefault());
            final List<Address> addresses = geocoder.getFromLocation(
                    location.getLatitude(), location.getLongitude(), 1);
            if (addresses == null || addresses.isEmpty()) {
                return null;
            }
            final Address address = addresses.get(0);
            if (address.getLocality() != null && !address.getLocality().trim().isEmpty()) {
                return address.getLocality();
            }
            if (address.getSubAdminArea() != null && !address.getSubAdminArea().trim().isEmpty()) {
                return address.getSubAdminArea();
            }
            return address.getAdminArea();
        }).subscribeOn(Schedulers.io())
                .observeOn(AndroidSchedulers.mainThread())
                .subscribe(value -> callback.accept(value), error -> callback.accept(null));
    }
}
