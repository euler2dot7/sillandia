// SPDX-License-Identifier: GPL-3.0-or-later
package it.sillabe.sillandia.ui.screen;

import android.content.Context;
import android.graphics.Rect;
import android.graphics.Typeface;
import android.view.Gravity;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import it.sillabe.sillandia.R;
import it.sillabe.sillandia.presentation.AppLang;
import it.sillabe.sillandia.ui.theme.Metrics;
import it.sillabe.sillandia.ui.theme.Palette;
import it.sillabe.sillandia.ui.widget.FlowLayout;
import it.sillabe.sillandia.ui.widget.PillView;
import it.sillabe.sillandia.ui.widget.RoundButton;

/**
 * The page for grown-ups: the language of the game, the privacy policy (Google
 * Play wants it inside the app as well) and the credits. Plain text with no
 * links, so a child who wanders in cannot leave the app from here. The text is
 * in the device's language, which is the parent's, not in the game's.
 */
public final class ParentsScreen extends LinearLayout {
    private static final float MAX_TEXT_WIDTH_DP = 640;

    /** Told which language was touched. */
    public interface OnLanguage {
        void onLanguage(AppLang chosen);
    }

    public ParentsScreen(Context context, Metrics m, Rect safe, AppLang current, OnLanguage onLanguage,
            Runnable onClose) {
        super(context);
        setOrientation(VERTICAL);
        setBackgroundColor(Palette.SKY_BOTTOM);
        int side = Math.round(Math.max(m.dp(20), (m.width - m.dp(MAX_TEXT_WIDTH_DP)) / 2));
        int edge = Math.round(m.dp(14));
        setPadding(safe.left, safe.top + edge, safe.right, safe.bottom);

        RoundButton home = new RoundButton(context, "🏡", "home", 3, m.dp(56));
        home.setOnClickListener(v -> onClose.run());
        LayoutParams corner = new LayoutParams(LayoutParams.WRAP_CONTENT, LayoutParams.WRAP_CONTENT);
        corner.leftMargin = edge;
        corner.bottomMargin = Math.round(m.dp(10));
        addView(home, corner);

        LinearLayout languages = new LinearLayout(context);
        languages.setOrientation(VERTICAL);
        languages.setPadding(side, 0, side, Math.round(m.dp(16)));
        languages.addView(text(context, R.string.game_language, 16));
        // Three languages do not fit on one row of a phone.
        FlowLayout row = new FlowLayout(context, m.dp(8), m.dp(8), false);
        PillView selected = null;
        for (AppLang lang : AppLang.values()) {
            PillView pill = new PillView(context, lang.ownName(), m.dp(26)); // 48 units high, easy to touch
            pill.setSelected(lang == current);
            pill.setFocusable(true);
            pill.setOnClickListener(v -> onLanguage.onLanguage(lang));
            row.addView(pill);
            if (lang == current) selected = pill;
        }
        LayoutParams rowParams = new LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT);
        rowParams.topMargin = Math.round(m.dp(6));
        languages.addView(row, rowParams);
        addView(languages);

        LinearLayout column = new LinearLayout(context);
        column.setOrientation(VERTICAL);
        column.setPadding(side, 0, side, Math.round(m.dp(32)));
        TextView title = text(context, R.string.parents_title, 24);
        title.setTypeface(Typeface.DEFAULT_BOLD);
        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.P) {
            title.setAccessibilityHeading(true);
        }
        column.addView(title);
        column.addView(text(context, R.string.parents_text, 16));

        ScrollView scroll = new ScrollView(context); // can take the remote's focus, so a TV can scroll it
        scroll.setFocusable(true);
        scroll.addView(column);
        addView(scroll, new LayoutParams(LayoutParams.MATCH_PARENT, 0, 1f));
        if (m.tv && selected != null) selected.post(selected::requestFocus);
    }

    private static TextView text(Context context, int resource, float sp) {
        TextView view = new TextView(context);
        view.setText(context.getText(resource));
        view.setTextSize(sp);
        view.setTextColor(Palette.INK);
        view.setLineSpacing(0, 1.25f);
        view.setGravity(Gravity.START);
        return view;
    }
}
