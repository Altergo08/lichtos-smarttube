package com.liskovsoft.smartyoutubetv2.tv.ui.dialogs;

import android.content.Context;
import android.text.SpannableString;
import android.text.TextPaint;
import android.text.TextUtils;
import android.text.style.CharacterStyle;
import android.text.style.RelativeSizeSpan;

import androidx.preference.DialogPreference;
import androidx.preference.ListPreference;
import androidx.preference.MultiSelectListPreference;
import androidx.preference.Preference;
import androidx.preference.CheckBoxPreference;
import com.liskovsoft.sharedutils.helpers.MessageHelpers;
import com.liskovsoft.smartyoutubetv2.common.app.models.playback.ui.OptionCategory;
import com.liskovsoft.smartyoutubetv2.common.app.models.playback.ui.OptionItem;
import com.liskovsoft.smartyoutubetv2.tv.R;
import com.liskovsoft.smartyoutubetv2.tv.ui.dialogs.other.ChatPreference;
import com.liskovsoft.smartyoutubetv2.tv.ui.dialogs.other.CommentsPreference;
import com.liskovsoft.smartyoutubetv2.tv.ui.dialogs.other.StringListPreference;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

public class AppPreferenceManager {
    private final Context mContext;
    private final Runnable mOnChange;

    public static class ListPreferenceData {
        public final CharSequence[] entries;
        public final CharSequence[] values;
        public final String defaultValue;
        public final Set<String> defaultValues;

        public ListPreferenceData(CharSequence[] entries, CharSequence[] values, String defaultValue, Set<String> defaultValues) {
            this.entries = entries;
            this.values = values;
            this.defaultValue = defaultValue;
            this.defaultValues = defaultValues;
        }
    }

    public AppPreferenceManager(Context context) {
        this(context, null);
    }

    public AppPreferenceManager(Context context, Runnable onChange) {
        mContext = context;
        mOnChange = onChange;
    }

    public Preference createPreference(OptionCategory category) {
        switch (category.type) {
            case OptionCategory.TYPE_CHECKBOX_LIST:
                return createCheckedListPreference(category);
            case OptionCategory.TYPE_RADIO_LIST:
                return createRadioListPreference(category);
            case OptionCategory.TYPE_STRING_LIST:
                return createStringListPreference(category);
            case OptionCategory.TYPE_SINGLE_SWITCH:
                return createSwitchPreference(category);
            case OptionCategory.TYPE_SINGLE_BUTTON:
                return createButtonPreference(category);
            case OptionCategory.TYPE_LONG_TEXT:
                return createLongTextPreference(category);
            case OptionCategory.TYPE_CHAT:
                return createChatPreference(category);
            case OptionCategory.TYPE_COMMENTS:
                return createCommentsPreference(category);
        }

        throw  new IllegalStateException("Can't find matched preference for type: " + category.type);
    }

    private Preference createStringListPreference(OptionCategory category) {
        MultiSelectListPreference pref = new StringListPreference(mContext);

        initMultiSelectListPreference(category, pref);

        return pref;
    }

    private Preference createLongTextPreference(OptionCategory category) {
        MultiSelectListPreference pref = new StringListPreference(mContext);

        pref.setDialogMessage(category.options.get(0).getTitle());

        initMultiSelectListPreference(category, pref);

        return pref;
    }

    private Preference createChatPreference(OptionCategory category) {
        ChatPreference pref = new ChatPreference(mContext);

        OptionItem optionItem = category.options.get(0);
        pref.setChatReceiver(optionItem.getChatReceiver());

        initDialogPreference(category, pref);

        return pref;
    }

    private Preference createCommentsPreference(OptionCategory category) {
        CommentsPreference pref = new CommentsPreference(mContext);

        OptionItem optionItem = category.options.get(0);
        pref.setCommentsReceiver(optionItem.getCommentsReceiver());

        initDialogPreference(category, pref);

        return pref;
    }

    public Preference createButtonPreference(OptionCategory category) {
        Preference result = null;

        if (category.options.size() == 1) {
            OptionItem item = category.options.get(0);
            Preference preference = new Preference(mContext);
            preference.setPersistent(false);
            preference.setTitle(item.getTitle());
            preference.setOnPreferenceClickListener(pref -> {
                item.onSelect(true);
                return true;
            });

            result = preference;
        }

        return result;
    }

    public Preference createSwitchPreference(OptionCategory category) {
        Preference result = null;

        if (category.options.size() == 1) {
            OptionItem item = category.options.get(0);
            Preference preference = new CheckBoxPreference(mContext);
            preference.setPersistent(false);
            preference.setTitle(item.getTitle());
            preference.setDefaultValue(item.isSelected());
            preference.setOnPreferenceChangeListener((pref, newValue) -> {
                item.onSelect((boolean) newValue);
                return true;
            });

            result = preference;
        }

        return result;
    }

    public Preference createRadioListPreference(OptionCategory category) {
        ListPreference pref = new ListPreference(mContext);

        initSingleSelectListPreference(category, pref);

        return pref;
    }

    public Preference createCheckedListPreference(OptionCategory category) {
        MultiSelectListPreference pref = new MultiSelectListPreference(mContext);

        initMultiSelectListPreference(category, pref);

        return pref;
    }

    private void initSingleSelectListPreference(OptionCategory category, ListPreference pref) {
        initDialogPreference(category, pref);

        ListPreferenceData prefData = createListPreferenceData(category.options);

        pref.setEntries(prefData.entries);
        pref.setEntryValues(prefData.values);
        pref.setValue(prefData.defaultValue);
        for (OptionItem item : category.options) {
            if (item.isSelected()) {
                showChosen(pref, item);
            }
        }

        pref.setOnPreferenceChangeListener((preference, newValue) -> {
            for (OptionItem optionItem : category.options) {
                if (newValue.equals(optionItem.toString())) {
                    optionItem.onSelect(true);
                    showChosen(pref, optionItem);
                    break;
                }
            }

            return true;
        });
    }

    private void initMultiSelectListPreference(OptionCategory category, MultiSelectListPreference pref) {
        initDialogPreference(category, pref);

        ListPreferenceData prefData = createListPreferenceData(category.options);

        pref.setEntries(prefData.entries);
        pref.setEntryValues(prefData.values);
        pref.setValues(prefData.defaultValues);

        pref.setOnPreferenceChangeListener((preference, newValue) -> {
            if (newValue instanceof Set) {
                Set<?> values = ((Set<?>) newValue); // All checked items. That don't means that this items is pressed recently.
                for (OptionItem item : category.options) {
                    boolean isSelected = false;
                    for (Object value : values) {
                        isSelected = value.equals(item.toString());
                        if (isSelected) {
                            break;
                        }
                    }

                    if (item.isSelected() != isSelected) {
                        if (isSelected) {
                            OptionItem[] requiredItems = item.getRequired();

                            if (requiredItems != null) {
                                for (OptionItem requiredItem : requiredItems) {
                                    if (!requiredItem.isSelected()) {
                                        MessageHelpers.showMessage(mContext, mContext.getString(R.string.require_checked, requiredItem.getTitle()));
                                    }
                                }
                            }

                            OptionItem[] radioItems = item.getRadio();

                            if (radioItems != null) {
                                for (OptionItem radioItem : radioItems) {
                                    radioItem.onSelect(false);
                                }

                                if (mOnChange != null) {
                                    mOnChange.run();
                                }
                            }
                        }

                        item.onSelect(isSelected);

                        return true;
                    }
                }
            }

            return false;
        });
    }

    public ListPreferenceData createListPreferenceData(List<OptionItem> items) {
        CharSequence[] titles = new CharSequence[items.size()];
        CharSequence[] hashes = new CharSequence[items.size()];
        String defaultValue = null;
        Set<String> defaultValues = new HashSet<>(); // used in multi set lists

        for (int i = 0; i < items.size(); i++) {
            OptionItem optionItem = items.get(i);

            CharSequence title = optionItem.getTitle();
            String value = optionItem.toString();

            // Note, multi lists don't have individual (per item) descriptions. So, append description to title.
            if (optionItem.getDescription() != null) {
                title = TextUtils.concat(title, "\n", quiet(optionItem.getDescription()));
            }

            titles[i] = title;
            hashes[i] = value;

            if (optionItem.isSelected()) {
                defaultValue = value;
                defaultValues.add(value);
            }
        }

        return new ListPreferenceData(titles, hashes, defaultValue, defaultValues);
    }

    /** Библиотека читает подпись как шаблон, и «100%» без удвоенного знака роняет весь список. */
    private static void showChosen(ListPreference pref, OptionItem item) {
        pref.setSummary(item.getTitle() != null ? item.getTitle().toString().replace("%", "%%") : null);
    }

    /** Пояснение мельче и бледнее названия, а цвет берёт у него: под пультом строка светлая. */
    private static CharSequence quiet(CharSequence text) {
        SpannableString result = new SpannableString(text);
        result.setSpan(new RelativeSizeSpan(0.75f), 0, result.length(), 0);
        result.setSpan(new CharacterStyle() {
            @Override
            public void updateDrawState(TextPaint paint) {
                paint.setAlpha(Math.round(paint.getAlpha() * 0.7f));
            }
        }, 0, result.length(), 0);
        return result;
    }

    private void initDialogPreference(OptionCategory category, DialogPreference pref) {
        pref.setPersistent(false);
        pref.setTitle(category.title);
        pref.setDialogTitle(category.title);
        pref.setKey(category.toString());
    }
}
