package com.liskovsoft.smartyoutubetv2.common.app.models.data;

import android.content.Context;
import android.util.AtomicFile;

import com.liskovsoft.sharedutils.helpers.Helpers;
import com.liskovsoft.sharedutils.mylogger.Log;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.nio.charset.Charset;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/** Прошлая лента каждого раздела: с неё он открывается сразу, пока свежая едет из сети. */
public final class FeedMemory {
    private static final String TAG = FeedMemory.class.getSimpleName();
    private static final Charset UTF8 = Charset.forName("UTF-8");
    private static final String SUFFIX = ".json";
    /** Хранится чуть больше, чем помещается на экран: остальное приедет раньше, чем до него долистают. */
    private static final int MAX_ROWS = 4;
    private static final int MAX_IN_ROW = 12;
    private static final int MAX_IN_GRID = 36;
    /** Лента старше этого уже ничего не говорит о том, что сейчас на YouTube. */
    private static final long MAX_AGE_MS = 7 * 24 * 60 * 60 * 1_000L;
    /** Трансляция за это время могла уже закончиться. */
    private static final long MAX_LIVE_AGE_MS = 60 * 60 * 1_000L;

    private static FeedMemory sInstance;
    private final File mDir;
    private final ExecutorService mDisk = Executors.newSingleThreadExecutor();
    /** Уже разобранные ленты. Показ меняет ролики, поэтому каждая отдаётся один раз. */
    private final Map<String, Feed> mReady = Collections.synchronizedMap(new HashMap<>());

    public interface OnFeed {
        void onFeed(Feed feed);
    }

    public static final class Feed {
        public final long savedAtMs;
        public final List<Row> rows;

        private Feed(long savedAtMs, List<Row> rows) {
            this.savedAtMs = savedAtMs;
            this.rows = rows;
        }
    }

    public static final class Row {
        public final String title;
        public final int type;
        /** Продолжения у ряда нет: короткие ряды без продолжения экран складывает вместе. */
        public final boolean isWhole;
        public final List<Video> videos;

        private Row(String title, int type, boolean isWhole, List<Video> videos) {
            this.title = title;
            this.type = type;
            this.isWhole = isWhole;
            this.videos = videos;
        }
    }

    /** Собирает свежую ленту по мере загрузки. */
    public final class Recorder {
        private final String mName;
        private final int mMaxRows;
        private final int mMaxInRow;
        private final List<Row> mRows = new ArrayList<>();
        private boolean mSaved;

        private Recorder(String name, boolean grid) {
            mName = name;
            mMaxRows = grid ? 1 : MAX_ROWS;
            mMaxInRow = grid ? MAX_IN_GRID : MAX_IN_ROW;
        }

        public void add(VideoGroup group) {
            if (mSaved || group == null || group.isEmpty()) {
                return;
            }

            List<Video> videos = new ArrayList<>();
            for (Video video : group.getVideos()) {
                if (videos.size() == mMaxInRow) {
                    break;
                }
                if (!video.isContinuation()) {
                    videos.add(video);
                }
            }
            mRows.add(new Row(group.getTitle(), group.getType(), group.isWhole(), videos));

            if (mRows.size() == mMaxRows) {
                save();
            }
        }

        public void save() {
            if (mSaved || mRows.isEmpty()) {
                return;
            }

            mSaved = true;
            long now = System.currentTimeMillis();
            mDisk.execute(() -> store(mName, new Feed(now, mRows)));
        }
    }

    private FeedMemory(Context context) {
        mDir = new File(context.getFilesDir(), "feeds");
    }

    public static synchronized FeedMemory instance(Context context) {
        if (sInstance == null) {
            sInstance = new FeedMemory(context.getApplicationContext());
        }

        return sInstance;
    }

    /** Читает ленту с диска заранее, чтобы экран её не ждал. */
    public void warmUp(String profile, int sectionId, OnFeed onFeed) {
        String name = name(profile, sectionId);
        mDisk.execute(() -> {
            Feed feed = mReady.get(name);
            if (feed == null) {
                feed = read(name);
            }
            if (feed != null) {
                mReady.put(name, feed);
                if (onFeed != null) {
                    onFeed.onFeed(feed);
                }
            }
        });
    }

    /** Лента раздела или null, если её нет или она слишком старая. */
    public Feed take(String profile, int sectionId) {
        String name = name(profile, sectionId);
        Feed feed = mReady.remove(name);
        if (feed == null) {
            feed = read(name);
        }
        if (feed == null) {
            return null;
        }

        warmUp(profile, sectionId, null); // раздел могут открыть ещё раз раньше, чем придёт свежая лента

        // Часы приставки до выхода в сеть показывают прошлое, такая лента не старая
        long age = System.currentTimeMillis() - feed.savedAtMs;
        if (age > MAX_AGE_MS) {
            return null;
        }
        if (age < 0 || age > MAX_LIVE_AGE_MS) {
            for (Row row : feed.rows) {
                Helpers.removeIf(row.videos, video -> video.isLive || video.isUpcoming);
            }
        }
        return feed;
    }

    public Recorder record(String profile, int sectionId, boolean grid) {
        return new Recorder(name(profile, sectionId), grid);
    }

    /** Убранное человеком не должно мелькнуть при следующем открытии. */
    public void forget(String profile, int sectionId, Video unwanted, boolean wholeAuthor) {
        if (unwanted == null) {
            return;
        }

        String name = name(profile, sectionId);
        String author = wholeAuthor ? unwanted.getAuthor() : null;
        mDisk.execute(() -> {
            Feed feed = read(name);
            if (feed == null) {
                return;
            }
            for (Row row : feed.rows) {
                Helpers.removeIf(row.videos, video -> video.equals(unwanted)
                        || author != null && author.equals(video.getAuthor()));
            }
            store(name, feed);
        });
    }

    public void forget(String profile, int sectionId) {
        String name = name(profile, sectionId);
        mDisk.execute(() -> delete(name));
    }

    /** Ленты вышедших аккаунтов на приставке не остаются. */
    public void keepOnly(Collection<String> profiles) {
        List<String> prefixes = new ArrayList<>();
        for (String profile : profiles) {
            prefixes.add(prefix(profile));
        }

        mDisk.execute(() -> {
            String[] names = mDir.list();
            if (names == null) {
                return;
            }
            for (String file : names) {
                if (!prefixes.contains(file.substring(0, Math.max(0, file.indexOf('_') + 1)))) {
                    delete(file.replace(SUFFIX, ""));
                }
            }
        });
    }

    /** Имя аккаунта в имени файла не видно. */
    private static String prefix(String profile) {
        return UUID.nameUUIDFromBytes(profile.getBytes(UTF8)) + "_";
    }

    private static String name(String profile, int sectionId) {
        return prefix(profile) + sectionId;
    }

    private void delete(String name) {
        mReady.remove(name);
        synchronized (mDir) {
            new AtomicFile(new File(mDir, name + SUFFIX)).delete();
        }
    }

    private Feed read(String name) {
        File file = new File(mDir, name + SUFFIX);
        if (!file.exists()) {
            return null;
        }

        try {
            byte[] text;
            synchronized (mDir) {
                text = new AtomicFile(file).readFully();
            }
            return parse(new String(text, UTF8));
        } catch (IOException | JSONException | RuntimeException e) {
            Log.e(TAG, "Can't read the feed: %s", e.getMessage());
            return null;
        }
    }

    private void store(String name, Feed feed) {
        try {
            String text = compose(feed);
            mReady.put(name, parse(text)); // до записи: экрану незачем ждать диск
            synchronized (mDir) {
                if (!mDir.isDirectory() && !mDir.mkdirs()) {
                    return;
                }
                AtomicFile file = new AtomicFile(new File(mDir, name + SUFFIX));
                FileOutputStream out = file.startWrite();
                try {
                    out.write(text.getBytes(UTF8));
                    file.finishWrite(out);
                } catch (IOException e) {
                    file.failWrite(out);
                    throw e;
                }
            }
        } catch (IOException | JSONException | RuntimeException e) {
            Log.e(TAG, "Can't save the feed: %s", e.getMessage());
        }
    }

    private static String compose(Feed feed) throws JSONException {
        JSONArray rows = new JSONArray();
        for (Row row : feed.rows) {
            JSONArray videos = new JSONArray();
            for (Video video : row.videos) {
                videos.put(compose(video));
            }
            JSONObject json = new JSONObject().put("title", row.title).put("type", row.type).put("videos", videos);
            flag(json, "isWhole", row.isWhole);
            rows.put(json);
        }
        return new JSONObject().put("at", feed.savedAtMs).put("rows", rows).toString();
    }

    private static Feed parse(String text) throws JSONException {
        JSONObject json = new JSONObject(text);
        JSONArray rows = json.getJSONArray("rows");
        List<Row> result = new ArrayList<>();
        for (int i = 0; i < rows.length(); i++) {
            JSONObject row = rows.getJSONObject(i);
            JSONArray videos = row.getJSONArray("videos");
            List<Video> list = new ArrayList<>();
            for (int j = 0; j < videos.length(); j++) {
                list.add(parse(videos.getJSONObject(j)));
            }
            result.add(new Row(text(row, "title"), row.optInt("type", -1), row.optBoolean("isWhole"), list));
        }
        return new Feed(json.getLong("at"), result);
    }

    /** Пустые поля не пишутся: put с null их пропускает. */
    private static JSONObject compose(Video video) throws JSONException {
        JSONObject json = new JSONObject()
                .put("title", video.title)
                .put("deArrowTitle", video.deArrowTitle)
                .put("secondTitle", video.secondTitle != null ? video.secondTitle.toString() : null)
                .put("category", video.category)
                .put("itemType", video.itemType)
                .put("videoId", video.videoId)
                .put("channelId", video.channelId)
                .put("playlistId", video.playlistId)
                .put("playlistIndex", video.playlistIndex)
                .put("playlistParams", video.playlistParams)
                .put("reloadPageKey", video.reloadPageKey)
                .put("bgImageUrl", video.bgImageUrl)
                .put("cardImageUrl", video.cardImageUrl)
                .put("altCardImageUrl", video.altCardImageUrl)
                .put("author", video.author)
                .put("badge", video.badge)
                .put("previewUrl", video.previewUrl)
                .put("startTimeSeconds", video.startTimeSeconds)
                .put("durationMs", video.getDurationMs())
                .put("searchQuery", video.searchQuery);
        if (!Float.isNaN(video.percentWatched) && !Float.isInfinite(video.percentWatched)) {
            json.put("percentWatched", video.percentWatched);
        }
        flag(json, "hasNewContent", video.hasNewContent);
        flag(json, "isLive", video.isLive);
        flag(json, "isUpcoming", video.isUpcoming);
        flag(json, "isShorts", video.isShorts);
        return json;
    }

    private static Video parse(JSONObject json) {
        Video video = new Video();
        video.title = text(json, "title");
        video.deArrowTitle = text(json, "deArrowTitle");
        video.secondTitle = text(json, "secondTitle");
        video.category = text(json, "category");
        video.itemType = json.optInt("itemType", -1);
        video.videoId = text(json, "videoId");
        video.channelId = text(json, "channelId");
        video.playlistId = text(json, "playlistId");
        video.playlistIndex = json.optInt("playlistIndex", -1);
        video.playlistParams = text(json, "playlistParams");
        video.reloadPageKey = text(json, "reloadPageKey");
        video.bgImageUrl = text(json, "bgImageUrl");
        video.cardImageUrl = text(json, "cardImageUrl");
        video.altCardImageUrl = text(json, "altCardImageUrl");
        video.author = text(json, "author");
        video.badge = text(json, "badge");
        video.previewUrl = text(json, "previewUrl");
        video.startTimeSeconds = json.optInt("startTimeSeconds");
        video.setDurationMs(json.optLong("durationMs", -1));
        video.searchQuery = text(json, "searchQuery");
        video.percentWatched = (float) json.optDouble("percentWatched", -1);
        video.hasNewContent = json.optBoolean("hasNewContent");
        video.isLive = json.optBoolean("isLive");
        video.isUpcoming = json.optBoolean("isUpcoming");
        video.isShorts = json.optBoolean("isShorts");
        if (video.videoId == null) { // плейлисты и каналы открываются через исходный элемент
            video.mediaItem = SimpleMediaItem.from(video);
        }
        return video;
    }

    private static void flag(JSONObject json, String key, boolean value) throws JSONException {
        if (value) {
            json.put(key, true);
        }
    }

    private static String text(JSONObject json, String key) {
        return json.isNull(key) ? null : json.optString(key, null);
    }
}
