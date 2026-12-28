package com.liskovsoft.smartyoutubetv2.common.app.models.playback.ui;

import android.graphics.Color;

public class SeekBarSegment {
    public float startProgress;
    public float endProgress;
    public int color = Color.GREEN;
    /** Граница между главами: на полосе это просвет, а не цветной отрезок. */
    public boolean isGap;
}
