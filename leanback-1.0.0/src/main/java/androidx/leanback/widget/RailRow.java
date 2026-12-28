package androidx.leanback.widget;

/** Строка бокового меню, которая умеет сворачиваться до значка. */
public interface RailRow {
    /** 0 — виден один значок, 1 — значок и подпись. */
    void setOpenness(float openness);

    /** Открыт ли сейчас раздел этой строки. */
    void setChosen(boolean chosen);
}
