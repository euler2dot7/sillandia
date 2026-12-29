// SPDX-License-Identifier: GPL-3.0-or-later
package it.sillabe.sillandia.ui;

import android.annotation.SuppressLint;
import android.app.Activity;
import android.app.UiModeManager;
import android.content.Context;
import android.content.pm.ActivityInfo;
import android.content.pm.ApplicationInfo;
import android.content.pm.PackageManager;
import android.content.res.Configuration;
import android.graphics.Rect;
import android.os.Build;
import android.os.Bundle;
import android.util.Log;
import android.view.DisplayCutout;
import android.view.View;
import android.view.WindowInsets;
import android.view.WindowInsetsController;
import android.widget.FrameLayout;
import android.window.OnBackInvokedDispatcher;
import it.sillabe.sillandia.app.App;
import it.sillabe.sillandia.domain.RoundFactory;
import it.sillabe.sillandia.domain.model.GameMode;
import it.sillabe.sillandia.presentation.AppLang;
import it.sillabe.sillandia.presentation.BuildGameController;
import it.sillabe.sillandia.presentation.FirstSyllableGameController;
import it.sillabe.sillandia.presentation.GameController;
import it.sillabe.sillandia.presentation.ListenGameController;
import it.sillabe.sillandia.presentation.MatchImageGameController;
import it.sillabe.sillandia.presentation.RiverGameController;
import it.sillabe.sillandia.presentation.UiStrings;
import it.sillabe.sillandia.ui.screen.GameScreen;
import it.sillabe.sillandia.ui.screen.HomeScreen;
import it.sillabe.sillandia.ui.screen.ParentsScreen;
import it.sillabe.sillandia.ui.theme.Metrics;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Random;

/**
 * The only activity. It decides what is on screen (home, one game or the
 * parents' page) and rebuilds the screen whenever the window changes size.
 * Works with touch (phones, tablets) and with a remote (TVs).
 */
public final class MainActivity extends Activity implements HomeScreen.Actions {
    private static final String TAG = "Sillandia";
    /** Some TVs cut off about 5% of the picture at the edges: 48 x 27 of a TV's 960 x 540 units. */
    private static final int TV_MARGIN_X_DP = 48, TV_MARGIN_Y_DP = 27;
    private static final int SCREEN_FADE_MS = 350;

    private App app;
    private FrameLayout root;
    private boolean tv;
    private boolean debuggable;
    private RoundFactory factory;
    private GameController game;
    private GameScreen gameScreen;
    private boolean parentsPage;
    private boolean welcomed;
    private String lastLoggedRound;

    @Override
    protected void onCreate(Bundle saved) {
        super.onCreate(saved);
        app = (App) getApplication();
        tv = isTelevision();
        debuggable = (getApplicationInfo().flags & ApplicationInfo.FLAG_DEBUGGABLE) != 0;
        it.sillabe.sillandia.ui.widget.RiverView.trace = debuggable;
        // Phones: upright only (the game columns would overflow sideways).
        // Tablets and TVs are free. The device's own smallest width is used,
        // not the window's, which can look like a phone inside a letterbox.
        boolean phone = !tv && getResources().getConfiguration().smallestScreenWidthDp < 600;
        setRequestedOrientation(phone ? ActivityInfo.SCREEN_ORIENTATION_SENSOR_PORTRAIT
                : ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED);

        factory = newFactory();

        root = new FrameLayout(this) {
            @Override
            protected void onSizeChanged(int w, int h, int oldW, int oldH) {
                super.onSizeChanged(w, h, oldW, oldH);
                post(() -> showCurrentScreen(false)); // new size (first layout, rotation): lay out again
            }
        };
        root.setClipChildren(false);
        setContentView(root);
        hideSystemBars();

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            getOnBackInvokedDispatcher().registerOnBackInvokedCallback(
                    OnBackInvokedDispatcher.PRIORITY_DEFAULT, this::onBack);
        }
    }

    @Override
    public void onWindowFocusChanged(boolean hasFocus) {
        super.onWindowFocusChanged(hasFocus);
        if (hasFocus) hideSystemBars();
    }

    @Override
    protected void onPause() {
        super.onPause();
        // In the background the delayed save might never fire: write now.
        app.progress.flush();
        // And be quiet: a kids' app must not keep talking over something else.
        app.speech.setSilent(true);
    }

    @Override
    protected void onResume() {
        super.onResume();
        app.speech.setSilent(false);
        if (game != null) root.post(() -> {
            if (game != null) game.replay(); // say the task again, it was cut off
        });
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (game != null) game.dispose();
        app.speech.stop();
    }

    // ---- what is on screen ----

    /** Builds the screen for the current state at the current window size. */
    private void showCurrentScreen(boolean fadeIn) {
        if (root.getWidth() == 0 || root.getHeight() == 0) return;
        Metrics metrics = new Metrics(root.getWidth(), root.getHeight(),
                getResources().getDisplayMetrics().density, tv);
        UiStrings strings = UiStrings.of(app.language());
        View screen;
        if (parentsPage) {
            gameScreen = null;
            screen = new ParentsScreen(this, metrics, safeArea(), app.language(), this::chooseLanguage,
                    this::closeParentsPage);
        } else if (game == null) {
            gameScreen = null;
            HomeScreen home = new HomeScreen(this, strings, app.progress.totalStars(), metrics, safeArea(), this);
            if (tv) home.focusFirstCard();
            screen = home;
        } else {
            gameScreen = new GameScreen(this, game, strings, metrics, safeArea(), this::goHome);
            screen = gameScreen;
            game.setListener(() -> {
                logRound();
                if (gameScreen != null) gameScreen.onChanged();
            });
            game.setOnCelebration(() -> {
                if (gameScreen != null) gameScreen.celebrate();
            });
        }
        root.removeAllViews();
        root.addView(screen, new FrameLayout.LayoutParams(FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.MATCH_PARENT));
        if (fadeIn) {
            screen.setAlpha(0f);
            screen.animate().alpha(1f).setDuration(SCREEN_FADE_MS).start();
        }
        if (!welcomed) {
            welcomed = true;
            app.speech.play("welcome", null);
        }
    }

    private void goHome() {
        if (game == null) return;
        game.dispose();
        game = null;
        showCurrentScreen(true);
        app.speech.play("welcome", null);
    }

    // ---- HomeScreen.Actions ----

    @Override
    public void onPlay(int gameIndex) {
        app.speech.stop();
        if (game != null) game.dispose();
        game = newGame(gameIndex);
        lastLoggedRound = null;
        showCurrentScreen(true);
        game.start();
    }

    @Override
    public void onParents() {
        app.speech.stop();
        parentsPage = true;
        showCurrentScreen(true);
    }

    /** The parents' page stays open, with the new choice marked; Dino says hello in the new language. */
    private void chooseLanguage(AppLang chosen) {
        if (chosen != app.language()) {
            app.useLanguage(chosen);
            factory = newFactory();
            showCurrentScreen(false);
        }
        app.speech.play("welcome", null);
    }

    private void closeParentsPage() {
        parentsPage = false;
        showCurrentScreen(true);
    }

    @Override
    public void onMascotTapped() {
        app.speech.play("welcome", null);
    }

    private GameController newGame(int index) {
        String namespace = app.language().key();
        switch (index) {
            case 0:
                return new ListenGameController(app.speech, app.fx, factory, app.scheduler, app.progress, namespace);
            case 1:
                return new BuildGameController(app.speech, app.fx, factory, app.scheduler, app.progress, namespace);
            case 2:
                return new FirstSyllableGameController(app.speech, app.fx, factory, app.scheduler, app.progress,
                        namespace);
            case 3:
                return new MatchImageGameController(app.speech, app.fx, factory, app.scheduler, app.progress,
                        namespace);
            default:
                return new RiverGameController(app.speech, app.fx, factory, app.scheduler, app.progress, namespace);
        }
    }

    /**
     * Items answered wrongly in past sessions start in the review queue:
     * what was hard comes back soon as a target.
     */
    private RoundFactory newFactory() {
        Map<GameMode, List<String>> seed = new EnumMap<>(GameMode.class);
        for (String key : app.progress.errorsInNamespace(app.language().key()).keySet()) {
            String[] parts = key.split("/");
            if (parts.length != 3) continue;
            GameMode mode = GameMode.fromKey(parts[1]);
            if (mode == null) continue;
            List<String> items = seed.get(mode);
            if (items == null) seed.put(mode, items = new ArrayList<>());
            items.add(parts[2]);
        }
        return new RoundFactory(app.content(), new Random(), seed);
    }

    // ---- Back ----

    /** Android 12 and older only; newer versions use the callback registered in onCreate. */
    @Override
    @SuppressLint("GestureBackNavigation")
    @SuppressWarnings("deprecation")
    public void onBackPressed() {
        onBack();
    }

    /**
     * Back inside a game or on the parents' page returns to the home screen.
     * From the home screen it leaves the app at once, as Google Play asks of
     * TV apps too (no "press again to exit").
     */
    private void onBack() {
        if (parentsPage) {
            closeParentsPage();
            return;
        }
        if (game != null) {
            goHome();
            return;
        }
        finish();
    }

    // ---- device details ----

    private boolean isTelevision() {
        UiModeManager uiMode = (UiModeManager) getSystemService(Context.UI_MODE_SERVICE);
        return getPackageManager().hasSystemFeature(PackageManager.FEATURE_LEANBACK)
                || (uiMode != null && uiMode.getCurrentModeType() == Configuration.UI_MODE_TYPE_TELEVISION);
    }

    /** Full screen: the system bars come back with a swipe and hide again by themselves. */
    @SuppressWarnings("deprecation")
    private void hideSystemBars() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            getWindow().setDecorFitsSystemWindows(false);
            WindowInsetsController controller = getWindow().getInsetsController();
            if (controller != null) {
                controller.hide(WindowInsets.Type.systemBars());
                controller.setSystemBarsBehavior(WindowInsetsController.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE);
            }
        } else {
            getWindow().getDecorView().setSystemUiVisibility(View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY
                    | View.SYSTEM_UI_FLAG_FULLSCREEN | View.SYSTEM_UI_FLAG_HIDE_NAVIGATION
                    | View.SYSTEM_UI_FLAG_LAYOUT_STABLE | View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN
                    | View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION);
        }
    }

    /** The margins that keep content clear of a camera notch, or of the edges a TV may cut off. */
    private Rect safeArea() {
        Rect safe = new Rect();
        if (tv) {
            float density = getResources().getDisplayMetrics().density;
            int x = Math.round(TV_MARGIN_X_DP * density), y = Math.round(TV_MARGIN_Y_DP * density);
            safe.set(x, y, x, y);
            return safe;
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            WindowInsets insets = root.getRootWindowInsets();
            DisplayCutout cutout = insets == null ? null : insets.getDisplayCutout();
            if (cutout != null) {
                safe.set(cutout.getSafeInsetLeft(), cutout.getSafeInsetTop(), cutout.getSafeInsetRight(),
                        cutout.getSafeInsetBottom());
            }
        }
        return safe;
    }

    /**
     * In debug builds only, writes each new round to the log, so automated
     * tests driving a device know what the right answer is.
     */
    private void logRound() {
        if (!debuggable || game == null) return;
        String round = "mode=" + game.mode().key() + " item=" + game.currentItemText() + " answer="
                + game.answerLabel() + " stars=" + game.stars() + " mistakes=" + game.mistakes()
                + " input=" + game.inputEnabled() + " locked=" + game.locked() + " hint=" + game.hintIndex();
        if (round.equals(lastLoggedRound)) return;
        lastLoggedRound = round;
        Log.d(TAG, round);
    }
}
