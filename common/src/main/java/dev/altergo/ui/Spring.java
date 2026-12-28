package dev.altergo.ui;

/**
 * Число на пружине. Цель можно менять на ходу: скорость сохраняется, поэтому движение
 * не спотыкается, даже когда стрелку жмут снова и снова.
 */
final class Spring {
    float value;
    float speed;
    float target;

    /** Как быстро пружина тянет, в долях за секунду. */
    private final double pull;
    private final double damping;
    /** Частота качания, у пружины без отскока ноль. */
    private final double swing;

    /**
     * @param stiffness жёсткость, как в таблице Material 3
     * @param damping   1 — без отскока, меньше — проскакивает и возвращается
     */
    Spring(float stiffness, float damping) {
        pull = Math.sqrt(stiffness);
        this.damping = damping;
        swing = pull * Math.sqrt(Math.max(0, 1 - damping * damping));
    }

    /** Без отскока, примерно за 0,3 секунды почти на месте. */
    Spring() {
        this(324, 1);
    }

    void jump(float to) {
        value = to;
        target = to;
        speed = 0;
    }

    /** Точное решение, а не шажки, поэтому пропущенный кадр не сбивает движение. false — приехали. */
    boolean step(float seconds, float precision) {
        double away = value - target;
        double left = Math.exp(-damping * pull * seconds);
        double push = speed + damping * pull * away;
        if (swing == 0) {
            value = (float) (target + (away + push * seconds) * left);
            speed = (float) ((speed - pull * push * seconds) * left);
        } else {
            double cos = Math.cos(swing * seconds);
            double sin = Math.sin(swing * seconds);
            value = (float) (target + (away * cos + push / swing * sin) * left);
            speed = (float) ((speed * cos - (damping * pull * push / swing + away * swing) * sin) * left);
        }
        if (Math.abs(value - target) < precision && Math.abs(speed) < precision * pull) {
            jump(target);
            return false;
        }
        return true;
    }
}
