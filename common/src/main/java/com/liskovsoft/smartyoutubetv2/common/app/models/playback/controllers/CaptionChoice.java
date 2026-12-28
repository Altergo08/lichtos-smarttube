package com.liskovsoft.smartyoutubetv2.common.app.models.playback.controllers;

import com.liskovsoft.smartyoutubetv2.common.exoplayer.selector.FormatItem;
import com.liskovsoft.smartyoutubetv2.common.exoplayer.selector.track.SubtitleTrack;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;

/**
 * Какие субтитры человеку ближе: сначала те, что он уже включал, потом на его языке, потом перевод на него,
 * потом остальные. По алфавиту первым шёл бы абхазский.
 */
final class CaptionChoice {
    private static final int NOT_WORDS = 0;
    private static final int TRANSLATED = 1;
    private static final int LIVE = 2;
    private static final int OWN_TRANSLATED = 3;
    private static final int OWN = 4;
    private static final int CHOSEN_BEFORE = 1_000;

    private CaptionChoice() {
    }

    /** Самые близкие или null, если у ролика субтитров нет. */
    static FormatItem best(List<FormatItem> all, List<FormatItem> chosenBefore) {
        FormatItem best = null;
        int bestRank = NOT_WORDS;
        if (all != null) {
            for (FormatItem one : all) {
                int rank = rank(one, chosenBefore);
                if (rank > bestRank) {
                    best = one;
                    bestRank = rank;
                }
            }
        }
        return best;
    }

    /** Весь список: «выключены», а дальше от самых близких к далёким. Соседи по близости остаются по алфавиту. */
    static List<FormatItem> sorted(List<FormatItem> all, List<FormatItem> chosenBefore) {
        List<FormatItem> result = all == null ? new ArrayList<>() : new ArrayList<>(all);
        Collections.sort(result, (a, b) -> Integer.compare(place(b, chosenBefore), place(a, chosenBefore)));
        return result;
    }

    private static int place(FormatItem one, List<FormatItem> chosenBefore) {
        return one.isDefault() ? Integer.MAX_VALUE : rank(one, chosenBefore);
    }

    private static int rank(FormatItem one, List<FormatItem> chosenBefore) {
        if (one.isDefault() || one.getLanguage() == null) {
            return NOT_WORDS;
        }
        int before = chosenBefore.indexOf(one);
        if (before >= 0) {
            return CHOSEN_BEFORE - before;
        }
        boolean translated = SubtitleTrack.isAuto(one.getLanguage());
        Locale own = Locale.getDefault();
        String name = one.getLanguage().toLowerCase(own);
        if (name.startsWith(own.getDisplayLanguage(own).toLowerCase(own))
                || name.startsWith(own.getDisplayLanguage(Locale.ENGLISH).toLowerCase(own))) {
            return translated ? OWN_TRANSLATED : OWN;
        }
        return translated ? TRANSLATED : LIVE;
    }
}
