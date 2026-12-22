package com.gathin.tvhome;

import android.service.dreams.DreamService;
import android.view.View;
import android.widget.TextView;

/**
 * Screensaver: the launcher's thin clock and date on black, over a slow ambient glow (ClockScene).
 * No network, no images: cheap enough for a 1 GB TV.
 */
public class ClockDream extends DreamService {

    private ClockScene scene;
    private TextView shamsiDate;

    @Override
    protected void attachBaseContext(android.content.Context base) {
        super.attachBaseContext(LauncherLocale.wrap(base));   // the theme's locale, as ClockActivity
    }

    @Override
    public void onAttachedToWindow() {
        super.onAttachedToWindow();
        setInteractive(false);   // any key wakes the TV back to where it was
        setFullscreen(true);
        setScreenBright(false);
        setContentView(R.layout.dream_clock);
        Config cfg = Config.load(this);
        ClockFormat.apply(getWindow().getDecorView(), cfg.clockFormat);
        shamsiDate = findViewById(R.id.dreamShamsiDate);
        updateShamsi(cfg.shamsiDate);
        scene = new ClockScene(getWindow().getDecorView());
        scene.useHomeWallpaper(this);
    }

    private void updateShamsi(boolean show) {
        if (shamsiDate == null) return;
        shamsiDate.setVisibility(show ? View.VISIBLE : View.GONE);
        if (show) shamsiDate.setText(Shamsi.today(getResources()));
    }

    @Override
    public void onDreamingStarted() {
        super.onDreamingStarted();
        updateShamsi(Config.load(this).shamsiDate);
        scene.start();
    }

    @Override
    public void onDreamingStopped() {
        scene.stop();
        super.onDreamingStopped();
    }

    @Override
    public void onDetachedFromWindow() {
        if (scene != null) scene.stop();
        super.onDetachedFromWindow();
    }
}
