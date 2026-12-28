package com.liskovsoft.smartyoutubetv2.common.app.models.data;

import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Ролики каналов из подписок, которым меньше суток. Их и отмечает «Новое» на «Главной». */
public final class FreshUploads {
    private static final long SECOND_MS = 1_000;
    private static final long MINUTE_MS = 60 * SECOND_MS;
    private static final long HOUR_MS = 60 * MINUTE_MS;
    private static final long NEW_MS = 24 * HOUR_MS;
    /** YouTube отдаёт не время выхода, а готовую подпись вроде «16 часов назад». */
    private static final Pattern AGE = Pattern.compile("(\\d+)[\\s\\u00A0]*(\\p{L}+)");
    /** Канал, просмотры и время YouTube разделяет то точкой, то пустым местом. */
    private static final Pattern DIVIDER = Pattern.compile("[\\u2022\\u00B7]|[\\s\\u00A0]{2,}");
    private static final String[] SECONDS = {"сек", "sec"};
    private static final String[] MINUTES = {"мин", "хв", "min"};
    private static final String[] HOURS = {"ч", "годин", "hour", "hr"};
    /** Украинский час в короткой записи пишется как русский год, различает их только «тому». */
    private static final String SHORT_HOUR = "год";
    private static final String UKRAINIAN_AGO = "тому";
    /** До какого времени ролик считается новым. */
    private static volatile Map<String, Long> sNewUntilMs = Collections.emptyMap();

    private FreshUploads() {
    }

    /** Запоминает новинки из ленты подписок, полученной в указанное время. */
    public static void learn(List<Video> uploads, long receivedAtMs) {
        Map<String, Long> until = new HashMap<>();
        for (Video video : uploads) {
            long age = video.videoId != null && !video.isLive && !video.isUpcoming && !video.isShorts ? ageMs(video.secondTitle) : -1;
            if (age >= 0 && age < NEW_MS) {
                until.put(video.videoId, receivedAtMs - age + NEW_MS);
            }
        }
        sNewUntilMs = until;
    }

    public static void clear() {
        sNewUntilMs = Collections.emptyMap();
    }

    /** Начатый ролик новым уже не считается. */
    public static boolean isNew(Video video) {
        if (video == null || video.videoId == null || video.percentWatched > 0) {
            return false;
        }

        Long until = sNewUntilMs.get(video.videoId);
        return until != null && until > System.currentTimeMillis();
    }

    /** Возраст ролика по подписи или -1, если ему больше суток или подпись непонятна. */
    static long ageMs(CharSequence info) {
        if (info == null) {
            return -1;
        }

        String[] parts = DIVIDER.split(info);
        Matcher matcher = AGE.matcher(parts[parts.length - 1]);
        if (!matcher.find()) {
            return -1;
        }

        String unit = matcher.group(2).toLowerCase(Locale.ROOT);
        boolean isHour = starts(unit, HOURS) || (unit.equals(SHORT_HOUR) && parts[parts.length - 1].contains(UKRAINIAN_AGO));
        long step = isHour ? HOUR_MS : starts(unit, MINUTES) ? MINUTE_MS : starts(unit, SECONDS) ? SECOND_MS : -1;
        // Длинное число здесь может быть только ошибкой разбора
        return step != -1 && matcher.group(1).length() < 4 ? Integer.parseInt(matcher.group(1)) * step : -1;
    }

    private static boolean starts(String unit, String[] beginnings) {
        for (String beginning : beginnings) {
            if (unit.startsWith(beginning)) {
                return true;
            }
        }
        return false;
    }
}
