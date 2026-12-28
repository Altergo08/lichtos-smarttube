package com.liskovsoft.googlecommon.common.converters.jsonpath.typeadapter;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonPrimitive;
import com.jayway.jsonpath.ParseContext;
import com.liskovsoft.googlecommon.common.converters.jsonpath.JsonPathObj;
import com.liskovsoft.sharedutils.mylogger.Log;
import com.liskovsoft.googlecommon.common.helpers.ReflectionHelper;

import java.io.InputStream;
import java.lang.reflect.Field;
import java.lang.reflect.Type;
import java.util.ArrayList;
import java.util.List;

public class JsonPathTypeAdapter<T> {
    private static final String TAG = JsonPathTypeAdapter.class.getSimpleName();
    private final ParseContext mParser;
    private final Class<?> mType;

    public JsonPathTypeAdapter(ParseContext parser, Class<?> type) {
        mParser = parser;
        mType = type;
    }

    public JsonPathTypeAdapter(ParseContext parser, Type type) {
        mParser = parser;
        mType = (Class<?>) type;
    }

    @SuppressWarnings("unchecked")
    public final T read(InputStream is) {
        is = process(is);

        JsonElement json = null;

        JsonTreePath[] jsonPath = JsonModel.getPaths(getGenericType());

        if (jsonPath != null) { // annotation on the same collection class
            JsonElement root = mParser.parse(is).json();
            for (JsonTreePath path : jsonPath) {
                json = (JsonElement) path.read(root, mParser);

                if (json != null) {
                    break;
                }
            }
        } else { // annotation on field
            json = parse(is);
        }

        T result = (T) readType(getGenericType(), json);

        //if (result == null) {
        //    // Dump root object
        //    ReflectionHelper.dumpDebugInfo(getGenericType(), json);
        //}

        return result;
    }

    /**
     * Enable additional processing like skipping first line etc
     */
    protected InputStream process(InputStream is) {
        return is;
    }

    private Class<?> getGenericType() {
        return mType;
    }

    private JsonElement parse(InputStream is) {
        if (is == null) {
            return null;
        }

        try {
            return mParser.parse(is).json();
        } catch (Exception e) { // not a json or the connection is broken
            e.printStackTrace();
        }

        return null;
    }

    /**
     * Вложенное читается из уже разобранного дерева: раньше каждый кусок превращался обратно в текст и разбирался заново.
     */
    private Object readType(Class<?> type, JsonElement json) {
        if (type == null || json == null) {
            return null;
        }

        Object obj = null;
        boolean done = false;

        try {
            JsonModel model = JsonModel.of(type);
            obj = model.newInstance();

            for (JsonModel.Item item : model.getItems()) {
                boolean result = processField(item, obj, json);

                // At least one field is set
                if (result) {
                    done = true;
                }
            }
        } catch (Exception e) {
            e.printStackTrace();
        }

        return done ? obj : null;
    }

    private boolean processField(JsonModel.Item item, Object obj, JsonElement json) {
        //Log.d(TAG, "Processing on thread: %s", Thread.currentThread().getName());

        boolean done = false;
        Field field = item.field;

        Object jsonVal = null;

        for (JsonTreePath path : item.paths) {
            jsonVal = path.read(json, mParser);

            if (jsonVal != null) {
                break;
            }
        }

        if (jsonVal == null) {
            return false;
        }

        try {
            if (JsonPathObj.class.isAssignableFrom(field.getType())) {
                Object val = readType(field.getType(), (JsonElement) jsonVal);
                field.set(obj, val);
            } else if (jsonVal instanceof JsonArray) {
                List<Object> list = null;
                Class<?> myType = ReflectionHelper.getGenericParamType(field);

                if (myType == null) {
                    Log.e(TAG, "Please, supply generic field for the list type: " + field);
                    return false;
                }

                for (JsonElement jsonObj : (JsonArray) jsonVal) {
                    Object listItem;

                    if (jsonObj instanceof JsonPrimitive) {
                        listItem = parsePrimitive((JsonPrimitive) jsonObj);
                    } else {
                        listItem = readType(myType, jsonObj);
                    }

                    if (listItem != null) {
                        if (list == null) {
                            list = new ArrayList<>();
                        }

                        list.add(listItem);
                    }
                }

                field.set(obj, list);
            } else if (jsonVal instanceof JsonPrimitive) {
                Object val = parsePrimitive((JsonPrimitive) jsonVal);

                field.set(obj, val);
            } else if (jsonVal instanceof JsonObject) {
                Object val = readType(field.getType(), (JsonElement) jsonVal);
                field.set(obj, val);
            }

            done = field.get(obj) != null; // field is set
        } catch (IllegalArgumentException e) {
            Log.d(TAG, "%s: Incompatible json value found %s. Same path on different types?", field.getType().getSimpleName(), jsonVal);
        } catch (IllegalAccessException e) {
            Log.d(TAG, "%s: Illegal access with value %s.", field.getType().getSimpleName(), jsonVal);
        }

        return done;
    }

    private Object parsePrimitive(JsonPrimitive jsonVal) {
        Object val;

        if (jsonVal.isNumber()) {
            if (jsonVal.toString().contains(".")) {
                val = jsonVal.getAsFloat(); // Float
            } else {
                val = jsonVal.getAsInt(); // Integer
            }
        } else if (jsonVal.isBoolean()) {
            val = jsonVal.getAsBoolean(); // Boolean
        } else {
            val = jsonVal.getAsString(); // String
        }

        return val;
    }
}
