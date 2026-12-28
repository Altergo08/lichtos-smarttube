package com.liskovsoft.leanbackassistant.channels;

import android.annotation.SuppressLint;
import android.content.ContentResolver;
import android.content.Context;
import android.database.Cursor;
import android.net.Uri;
import android.os.Build;

import androidx.tvprovider.media.tv.TvContractCompat;
import androidx.tvprovider.media.tv.TvContractCompat.WatchNextPrograms;
import androidx.tvprovider.media.tv.WatchNextProgram;

import com.liskovsoft.leanbackassistant.utils.AppUtil;
import com.liskovsoft.sharedutils.mylogger.Log;

import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/** Отмечает в телевизионной базе, что и до какого места смотрели: главный экран показывает это в «Недавнем». */
@SuppressLint("RestrictedApi")
public final class WatchedVideos {
    private static final String TAG = WatchedVideos.class.getSimpleName();
    private static final int MOST = 10;
    private static final ExecutorService WORKER = Executors.newSingleThreadExecutor();

    private WatchedVideos() {
    }

    public static void tell(Context context, String videoId, String title, String note, String poster,
            long positionMs, long durationMs) {
        if (Build.VERSION.SDK_INT < 26 || videoId == null || title == null || durationMs <= 0) {
            return;
        }
        Context app = context.getApplicationContext();
        WORKER.execute(() -> {
            try {
                save(app, videoId, new WatchNextProgram.Builder()
                        .setType(WatchNextPrograms.TYPE_CLIP)
                        .setWatchNextType(WatchNextPrograms.WATCH_NEXT_TYPE_CONTINUE)
                        .setLastEngagementTimeUtcMillis(System.currentTimeMillis())
                        .setTitle(title)
                        .setDescription(note)
                        .setPosterArtUri(poster == null ? null : Uri.parse(poster))
                        .setIntent(AppUtil.getInstance(app).createAppIntent("https://www.youtube.com/watch?v=" + videoId))
                        .setInternalProviderId(videoId)
                        .setLastPlaybackPositionMillis((int) positionMs)
                        .setDurationMillis((int) durationMs)
                        .build());
            } catch (RuntimeException e) {
                // На части приставок телевизионной базы нет, видео от этого играть не перестаёт.
                Log.e(TAG, "tv database refused: %s", e.getMessage());
            }
        });
    }

    /** Ролик в списке один, а старые строки уходят, чтобы база не росла. */
    private static void save(Context context, String videoId, WatchNextProgram program) {
        ContentResolver content = context.getContentResolver();
        long same = -1;
        int kept = 1;
        try (Cursor rows = content.query(WatchNextPrograms.CONTENT_URI,
                new String[] {WatchNextPrograms._ID, WatchNextPrograms.COLUMN_INTERNAL_PROVIDER_ID}, null, null,
                WatchNextPrograms.COLUMN_LAST_ENGAGEMENT_TIME_UTC_MILLIS + " DESC")) {
            while (rows != null && rows.moveToNext()) {
                if (videoId.equals(rows.getString(1))) {
                    same = rows.getLong(0);
                } else if (++kept > MOST) {
                    content.delete(TvContractCompat.buildWatchNextProgramUri(rows.getLong(0)), null, null);
                }
            }
        }
        if (same < 0) {
            content.insert(WatchNextPrograms.CONTENT_URI, program.toContentValues());
        } else {
            content.update(TvContractCompat.buildWatchNextProgramUri(same), program.toContentValues(), null, null);
        }
    }
}
