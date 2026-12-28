package dev.altergo.alive;

import android.app.Activity;
import android.app.Application;
import android.content.ContentProvider;
import android.content.ContentValues;
import android.content.pm.PackageManager;
import android.database.Cursor;
import android.net.Uri;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.os.Process;

import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * Отвечает сторожу обновлений, что программа жива. Если она падает при запуске, отвечать будет некому.
 * В манифесте window — какое окно открыть для проверки; без него хватает того, что программа запустилась.
 */
public final class Alive extends ContentProvider implements Application.ActivityLifecycleCallbacks {
    public static final String ASK = "alive";
    public static final String VERSION = "version";
    public static final String PROCESS = "process";
    /** Сколько окон открылось до конца. */
    public static final String OPENED = "opened";
    /** Главный поток отвечает, а не завис. */
    public static final String MOVING = "moving";
    /** Имя, под которым программа отвечает: её пакет и это окончание. */
    public static final String ADDRESS = ".alive";
    public static final String WINDOW = "window";
    private static final String PERMISSION = "android.permission.WRITE_SECURE_SETTINGS";
    private static final int WAIT_S = 8;

    private final AtomicInteger opened = new AtomicInteger();

    @Override
    public boolean onCreate() {
        ((Application) getContext().getApplicationContext()).registerActivityLifecycleCallbacks(this);
        return true;
    }

    @Override
    public Bundle call(String method, String argument, Bundle extras) {
        // Права из манифеста на этот вход не действуют, их проверяем сами.
        getContext().enforceCallingOrSelfPermission(PERMISSION, method);
        Bundle answer = new Bundle();
        try {
            answer.putLong(VERSION, getContext().getPackageManager()
                    .getPackageInfo(getContext().getPackageName(), 0).getLongVersionCode());
        } catch (PackageManager.NameNotFoundException e) {
            throw new IllegalStateException(e);
        }
        answer.putInt(PROCESS, Process.myPid());
        answer.putInt(OPENED, opened.get());
        answer.putBoolean(MOVING, moving());
        return answer;
    }

    private static boolean moving() {
        CountDownLatch turn = new CountDownLatch(1);
        new Handler(Looper.getMainLooper()).post(turn::countDown);
        try {
            return turn.await(WAIT_S, TimeUnit.SECONDS);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            return false;
        }
    }

    @Override
    public void onActivityPostCreated(Activity activity, Bundle state) {
        opened.incrementAndGet();
    }

    @Override
    public void onActivityCreated(Activity activity, Bundle state) {
    }

    @Override
    public void onActivityStarted(Activity activity) {
    }

    @Override
    public void onActivityResumed(Activity activity) {
    }

    @Override
    public void onActivityPaused(Activity activity) {
    }

    @Override
    public void onActivityStopped(Activity activity) {
    }

    @Override
    public void onActivitySaveInstanceState(Activity activity, Bundle state) {
    }

    @Override
    public void onActivityDestroyed(Activity activity) {
    }

    @Override
    public Cursor query(Uri uri, String[] columns, String where, String[] values, String order) {
        return null;
    }

    @Override
    public String getType(Uri uri) {
        return null;
    }

    @Override
    public Uri insert(Uri uri, ContentValues values) {
        return null;
    }

    @Override
    public int delete(Uri uri, String where, String[] values) {
        return 0;
    }

    @Override
    public int update(Uri uri, ContentValues values, String where, String[] arguments) {
        return 0;
    }
}
