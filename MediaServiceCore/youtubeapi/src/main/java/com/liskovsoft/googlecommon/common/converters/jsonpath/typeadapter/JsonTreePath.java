package com.liskovsoft.googlecommon.common.converters.jsonpath.typeadapter;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.jayway.jsonpath.JsonPath;
import com.jayway.jsonpath.ParseContext;
import com.jayway.jsonpath.PathNotFoundException;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * Путь вида $.a.b[0].c[*].d, пройденный прямо по дереву ответа.<br/>
 * Библиотека на каждый ненайденный путь бросает исключение, а в ответе о ролике таких путей сотни: на это уходило больше времени,
 * чем на сам разбор.
 */
final class JsonTreePath {
    private static final Object ALL = new Object();
    private final Object[] mSteps; // имя, номер или ALL; null - путь сложнее, его проходит библиотека
    private final JsonPath mLibraryPath;
    private final boolean mIsList;

    JsonTreePath(String path) {
        List<Object> steps = parse(path);

        mSteps = steps != null ? steps.toArray() : null;
        mLibraryPath = steps == null ? JsonPath.compile(path) : null;
        mIsList = steps != null && steps.contains(ALL);
    }

    /**
     * @return найденное (список для пути со звёздочкой) или null, если такого пути в ответе нет
     */
    Object read(JsonElement root, ParseContext library) {
        if (mSteps == null) {
            try {
                return library.parse((Object) root).read(mLibraryPath);
            } catch (PathNotFoundException e) {
                return null;
            }
        }

        if (!mIsList) {
            return walk(root, 0, null);
        }

        JsonArray result = new JsonArray();

        return walk(root, 0, result) != null ? result : null;
    }

    /**
     * @param result сюда складывается найденное после звёздочки
     * @return найденное, а для списка любое не null, если путь дошёл до звёздочки
     */
    private JsonElement walk(JsonElement element, int step, JsonArray result) {
        for (int i = step; i < mSteps.length; i++) {
            Object current = mSteps[i];

            if (current == ALL) {
                addAll(element, i + 1, result);
                return result;
            }

            element = current instanceof String ? getProperty(element, (String) current) : getItem(element, (Integer) current);

            if (element == null) {
                return null;
            }
        }

        return element;
    }

    private void addAll(JsonElement parent, int nextStep, JsonArray result) {
        if (parent.isJsonArray()) {
            for (JsonElement child : parent.getAsJsonArray()) {
                addChild(child, nextStep, result);
            }
        } else if (parent.isJsonObject()) {
            for (Map.Entry<String, JsonElement> child : parent.getAsJsonObject().entrySet()) {
                addChild(child.getValue(), nextStep, result);
            }
        }
    }

    private void addChild(JsonElement child, int nextStep, JsonArray result) {
        JsonElement found = walk(child, nextStep, result);

        if (found != null && found != result) { // вторая звёздочка всё сложила сама
            result.add(found);
        }
    }

    private static JsonElement getProperty(JsonElement element, String name) {
        return element.isJsonObject() ? ((JsonObject) element).get(name) : null;
    }

    private static JsonElement getItem(JsonElement element, int index) {
        if (!element.isJsonArray()) {
            return null;
        }

        JsonArray array = element.getAsJsonArray();

        return index < array.size() ? array.get(index) : null;
    }

    private static List<Object> parse(String path) {
        if (path.length() < 2 || path.charAt(0) != '$') {
            return null;
        }

        List<Object> steps = new ArrayList<>();
        int pos = 1;

        while (pos < path.length()) {
            char type = path.charAt(pos++);
            int start = pos;

            if (type == '.') {
                while (pos < path.length() && isNameChar(path.charAt(pos))) {
                    pos++;
                }

                if (pos == start) {
                    return null;
                }

                steps.add(path.substring(start, pos));
            } else if (type == '[') {
                int end = path.indexOf(']', pos);

                if (end == -1) {
                    return null;
                }

                String index = path.substring(start, end);

                if (index.equals("*")) {
                    steps.add(ALL);
                } else if (index.matches("[0-9]{1,6}")) {
                    steps.add(Integer.parseInt(index));
                } else {
                    return null;
                }

                pos = end + 1;
            } else {
                return null;
            }
        }

        return steps;
    }

    private static boolean isNameChar(char ch) {
        return (ch >= 'a' && ch <= 'z') || (ch >= 'A' && ch <= 'Z') || (ch >= '0' && ch <= '9') || ch == '_' || ch == '-';
    }
}
