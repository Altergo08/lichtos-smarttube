package com.liskovsoft.smartyoutubetv2.common.utils;

import android.content.Context;
import android.net.ConnectivityManager;
import android.net.Network;
import android.net.NetworkCapabilities;
import android.net.NetworkInfo;
import android.net.NetworkRequest;

import androidx.annotation.NonNull;

/** Ждёт, когда вернётся интернет, чтобы экран ожил сам, без нажатий. */
public final class NetworkReturn {
    /** Сеть уже есть, а адреса сайтов узнаются чуть позже. */
    private static final int SETTLE_MS = 1_500;
    private static ConnectivityManager.NetworkCallback sWaiting;

    private NetworkReturn() {
    }

    public static boolean isOffline(Context context) {
        NetworkInfo info = manager(context).getActiveNetworkInfo();
        return info == null || !info.isConnected();
    }

    /** Ждёт только последний, кто попросил. Сеть без выхода в интернет не считается. */
    public static synchronized void await(Context context, Runnable action) {
        ConnectivityManager manager = manager(context);
        cancel(manager);
        sWaiting = new ConnectivityManager.NetworkCallback() {
            @Override
            public void onAvailable(@NonNull Network network) {
                synchronized (NetworkReturn.class) {
                    if (sWaiting != this) {
                        return;
                    }
                    cancel(manager);
                }
                Utils.postDelayed(action, SETTLE_MS);
            }
        };
        manager.registerNetworkCallback(new NetworkRequest.Builder()
                .addCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
                .addCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED).build(), sWaiting);
    }

    private static void cancel(ConnectivityManager manager) {
        if (sWaiting != null) {
            manager.unregisterNetworkCallback(sWaiting);
            sWaiting = null;
        }
    }

    private static ConnectivityManager manager(Context context) {
        return (ConnectivityManager) context.getApplicationContext().getSystemService(Context.CONNECTIVITY_SERVICE);
    }
}
