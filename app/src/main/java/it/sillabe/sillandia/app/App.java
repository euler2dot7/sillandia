// SPDX-License-Identifier: GPL-3.0-or-later
package it.sillabe.sillandia.app;

import android.app.Application;
import it.sillabe.sillandia.data.AssetSpeechService;
import it.sillabe.sillandia.data.ChimeSoundEffects;
import it.sillabe.sillandia.data.DrawableWordsContent;
import it.sillabe.sillandia.data.EnglishContent;
import it.sillabe.sillandia.data.HandlerScheduler;
import it.sillabe.sillandia.data.ItalianContent;
import it.sillabe.sillandia.data.PrefsLanguageStore;
import it.sillabe.sillandia.data.PrefsProgressStore;
import it.sillabe.sillandia.data.RussianContent;
import it.sillabe.sillandia.domain.ProgressTracker;
import it.sillabe.sillandia.domain.port.ContentRepository;
import it.sillabe.sillandia.domain.port.Scheduler;
import it.sillabe.sillandia.domain.port.SoundEffects;
import it.sillabe.sillandia.presentation.AppLang;
import java.util.EnumMap;
import java.util.Map;

/**
 * Composition root: here, and only here, the concrete classes are built
 * and handed to the inner layers (manual dependency injection).
 */
public final class App extends Application {
    private static final String AUDIO = "audio/";

    public AssetSpeechService speech;
    public SoundEffects fx;
    public Scheduler scheduler;
    public ProgressTracker progress;
    private PrefsLanguageStore languages;
    private AppLang language;
    private final Map<AppLang, ContentRepository> contents = new EnumMap<>(AppLang.class);

    @Override
    public void onCreate() {
        super.onCreate();
        languages = new PrefsLanguageStore(this);
        language = languages.load();
        scheduler = new HandlerScheduler();
        speech = new AssetSpeechService(getAssets(), AUDIO + language.key());
        fx = new ChimeSoundEffects();
        progress = new ProgressTracker(new PrefsProgressStore(this), scheduler);
        progress.load();
        contents.put(AppLang.IT, new DrawableWordsContent(new ItalianContent()));
        contents.put(AppLang.RU, new DrawableWordsContent(new RussianContent()));
        contents.put(AppLang.EN, new DrawableWordsContent(new EnglishContent()));
    }

    /** The language of the games, the voice and the words on screen. */
    public AppLang language() {
        return language;
    }

    /** Changes the language of the games and remembers it. */
    public void useLanguage(AppLang chosen) {
        language = chosen;
        languages.save(chosen);
        speech.setFolder(AUDIO + chosen.key());
    }

    /** Syllables and words of the current language. */
    public ContentRepository content() {
        return contents.get(language);
    }
}
