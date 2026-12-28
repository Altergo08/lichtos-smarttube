package com.liskovsoft.googlecommon.common.converters.jsonpath.typeadapter;

import com.liskovsoft.googlecommon.common.converters.jsonpath.JsonPath;
import com.liskovsoft.googlecommon.common.helpers.ReflectionHelper;

import java.lang.reflect.Constructor;
import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Какие поля класса откуда брать в ответе. Запоминается, потому что спрашивать пометки у класса дорого, а одинаковых объектов в ответе
 * десятки.
 */
final class JsonModel {
    private static final Map<Class<?>, JsonModel> sModels = new ConcurrentHashMap<>();
    private final Constructor<?> mConstructor;
    private final List<Item> mItems = new ArrayList<>();

    static final class Item {
        final Field field;
        final JsonTreePath[] paths;

        private Item(Field field, JsonTreePath[] paths) {
            this.field = field;
            this.paths = paths;
        }
    }

    private JsonModel(Class<?> type) throws NoSuchMethodException {
        mConstructor = type.getConstructor();

        for (Field field : ReflectionHelper.getAllFields(type)) {
            JsonTreePath[] paths = getPaths(field.getAnnotation(JsonPath.class));

            if (paths != null) {
                field.setAccessible(true);
                mItems.add(new Item(field, paths));
            }
        }
    }

    static JsonModel of(Class<?> type) throws NoSuchMethodException {
        JsonModel model = sModels.get(type);

        if (model == null) {
            model = new JsonModel(type);
            sModels.put(type, model);
        }

        return model;
    }

    Object newInstance() throws ReflectiveOperationException {
        return mConstructor.newInstance();
    }

    List<Item> getItems() {
        return mItems;
    }

    static JsonTreePath[] getPaths(Class<?> type) {
        return getPaths(type.getAnnotation(JsonPath.class));
    }

    private static JsonTreePath[] getPaths(JsonPath annotation) {
        if (annotation == null) {
            return null;
        }

        String[] values = annotation.value();
        JsonTreePath[] paths = new JsonTreePath[values.length];

        for (int i = 0; i < values.length; i++) {
            paths[i] = new JsonTreePath(values[i]);
        }

        return paths;
    }
}
