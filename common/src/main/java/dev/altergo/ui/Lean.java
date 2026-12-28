package dev.altergo.ui;

import android.graphics.Camera;
import android.graphics.Matrix;
import android.view.InputDevice;
import android.view.MotionEvent;
import android.view.View;

import java.util.ArrayList;
import java.util.List;

/**
 * Палец ведут по телефону, а выбранное на телевизоре тянется за ним: сразу видно, где ты и что двигаешь.
 * Движение приходит обычным событием Android, поэтому система сама отдаёт его окну с выбором.
 * Этот файл собирается и в нашем YouTube, а там язык старее: без новых switch и var.
 */
public final class Lean {
    /** Эти оси никто больше не читает. По обычным X и Y Android сам нажимал бы стрелки. */
    public static final int ACROSS = MotionEvent.AXIS_GENERIC_1;
    public static final int DOWN = MotionEvent.AXIS_GENERIC_2;
    public static final int HELD = MotionEvent.AXIS_GENERIC_3;

    /** Единицы экрана высотой 720. */
    private static final float SHIFT = 9;
    private static final float GROW = 12;
    private static final float TILT = 9;
    private static final float CAMERA = -20;
    /** Что занимает почти весь экран, не выбранная плитка, а просто список или видео. */
    private static final float WHOLE = 0.6f;
    private static final float CLOSE = 0.002f;
    private static final float LONGEST_FRAME = 0.05f;

    private final View root;
    private final List<Pose> poses = new ArrayList<>();
    private final Camera camera = new Camera();
    private final Matrix matrix = new Matrix();
    private final Runnable frame = new Runnable() {
        @Override
        public void run() {
            move();
        }
    };
    private boolean moving;
    private long last;

    public Lean(View root) {
        this.root = root;
    }

    public static boolean fits(MotionEvent event) {
        return event.isFromSource(InputDevice.SOURCE_JOYSTICK)
                && event.getAxisValue(HELD) != 0;
    }

    /** chosen — что сейчас выбрано, null — ничего. */
    public void follow(View chosen, MotionEvent event) {
        boolean held = event.getAxisValue(HELD) > 0;
        View view = held && chosen != null && chosen.getHeight() < root.getHeight() * WHOLE ? chosen : null;
        Pose current = null;
        for (Pose pose : poses) {
            if (pose.view == view) {
                current = pose;
            } else {
                pose.release();
            }
        }
        if (view != null) {
            if (current == null) {
                current = new Pose(view);
                poses.add(current);
            }
            current.across.target = event.getAxisValue(ACROSS);
            current.down.target = event.getAxisValue(DOWN);
            current.held.target = 1;
        }
        wake();
    }

    public void release() {
        for (Pose pose : poses) {
            pose.release();
        }
        wake();
    }

    private void wake() {
        if (!moving && !poses.isEmpty()) {
            moving = true;
            last = 0;
            root.postOnAnimation(frame);
        }
    }

    private void move() {
        long now = root.getDrawingTime();
        float seconds = last == 0 ? 1 / 60f : Math.min(LONGEST_FRAME, (now - last) / 1000f);
        last = now;
        moving = false;
        for (int i = poses.size() - 1; i >= 0; i--) {
            Pose pose = poses.get(i);
            // Не «или» с коротким путём: шагнуть должны все три пружины.
            moving |= pose.across.step(seconds, CLOSE) | pose.down.step(seconds, CLOSE) | pose.held.step(seconds, CLOSE);
            if (pose.resting()) {
                pose.view.setAnimationMatrix(null);
                poses.remove(i);
            } else {
                pose.show();
            }
        }
        if (moving) {
            root.postOnAnimation(frame);
        }
    }

    private final class Pose {
        private final View view;
        private final Spring across = new Spring();
        private final Spring down = new Spring();
        private final Spring held = new Spring();

        Pose(View view) {
            this.view = view;
        }

        void release() {
            across.target = 0;
            down.target = 0;
            held.target = 0;
        }

        boolean resting() {
            return held.target == 0 && held.value == 0 && across.value == 0 && down.value == 0;
        }

        /** Отдельная матрица, а не сдвиг самой плитки: свои движения у неё идут как шли. */
        void show() {
            float unit = root.getHeight() / 720f;
            float width = view.getWidth();
            float height = view.getHeight();
            // Широкая строка от наклона разъезжается, ей хватает сдвига.
            float tilt = TILT * Math.max(0, 1 - width / root.getWidth() * 2);
            camera.save();
            camera.setLocation(0, 0, CAMERA);
            camera.rotateY(across.value * tilt);
            camera.rotateX(-down.value * tilt);
            camera.getMatrix(matrix);
            camera.restore();
            float grow = 1 + held.value * GROW * unit / Math.max(width, height);
            matrix.preTranslate(-width / 2, -height / 2);
            matrix.postScale(grow, grow);
            matrix.postTranslate(width / 2 + across.value * SHIFT * unit, height / 2 + down.value * SHIFT * unit);
            view.setAnimationMatrix(matrix);
        }
    }
}
