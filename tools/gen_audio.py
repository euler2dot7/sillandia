#!/usr/bin/env python3
# SPDX-License-Identifier: GPL-3.0-or-later
"""Makes the missing Italian and Russian recordings with edge-tts (see README.md).

Syllables are slowed down; phrases of praise have a cheerful tone.
Output: app/src/main/assets/audio/it/*.mp3 and .../ru/*.mp3
"""
import asyncio
import sys
from pathlib import Path

import edge_tts

VOICE = "it-IT-ElsaNeural"
VOICE_RU = "ru-RU-SvetlanaNeural"
AUDIO = Path(__file__).resolve().parent.parent / "app" / "src" / "main" / "assets" / "audio"
OUT = AUDIO / "it"
OUT_RU = AUDIO / "ru"

CONS = ["m", "p", "l", "n", "t", "d", "b", "f", "v", "r", "s", "c", "g", "z"]
VOW = ["a", "e", "i", "o", "u"]

WORDS = [
    "mela", "luna", "casa", "sole", "rana", "nave", "pane", "topo", "vaso",
    "pera", "dito", "mano", "cane", "ape", "uva", "fata", "rosa", "pino",
    "sedia", "banana", "farina", "patata", "limone", "camera", "balena",
    "bere", "bici", "boa", "buco", "cena", "ciliegia", "coda", "cubo",
    "dado", "deserto", "dono", "due", "festa", "filo", "foca", "fumo",
    "gara", "gelo", "giraffa", "gola", "gufo", "miele", "muro", "nido",
    "nube", "puma", "re", "rubinetto", "sirena", "sugo", "telefono",
    "tigre", "tubo", "viola", "volo", "zaino", "zebra", "zio", "zoo",
    "zufolo", "ago", "ala", "amo", "isola", "oca", "oro", "uno",
]

# syllables of the words that are not consonant + vowel: key -> spoken text (accented vowel)
EXTRA_SYL = {
    "lie": "liè",
    "gia": "già",
    "ser": "sèr",
    "sta": "stà",
    "raf": "ràf",
    "net": "nèt",
    "gre": "grè",
    "bra": "brà",
}

PHRASES = {
    "praise_1": "Bravissimo!",
    "praise_2": "Che bravo!",
    "praise_3": "Evviva!",
    "praise_4": "Perfetto!",
    "praise_5": "Fantastico!",
    "praise_6": "Sei un campione!",
    "retry_1": "Quasi! Prova ancora.",
    "retry_2": "Riprova!",
    "retry_3": "Ascolta bene.",
    "instr_listen": "Tocca la sillaba che senti!",
    "instr_build": "Costruisci la parola!",
    "instr_first": "Con quale sillaba comincia?",
    "instr_match": "Ascolta e tocca il disegno giusto!",
    "celebrate": "Hai vinto cinque stelle! Evviva!",
    "welcome": "Ciao! Sono Dino! Giochiamo con le sillabe?",
    "hint": "Guarda! Tocca questa!",
    "instr_river": "Prendi la sillaba giusta dal fiume!",
}


# the accent keeps the voice from spelling the syllable out ("ca" -> "ci a")
ACCENT = {"a": "à", "e": "è", "i": "ì", "o": "ò", "u": "ù"}

# -------------------------------------------------------------- Russian ----

RU_CONS = ["м", "п", "л", "н", "т", "д", "б", "в", "р", "с", "к", "г", "з", "х", "ш"]
RU_VOW = ["а", "о", "у", "ы", "и"]
RU_SKIP = {"кы", "гы", "хы", "шы"}

# stress mark U+0301: without it the voice spells single vowels out
STRESS = "\u0301"

# OPEN Russian syllables are unreliable: "во/по/ко" are read as prepositions with
# a weak vowel ("ва"), and "мо́" is spelled out ("эм-о"). So the voice says the CLOSED
# syllable with a final "т" ("вот", "мот"), which it always reads with a full vowel,
# and tools/cut_ru_t.py then cuts that /т/ off.

# words WITHOUT a stress mark: the voice knows them, and adding U+0301 by hand
# distorts them (for example "раке́та")
RU_WORDS = {
    w: w
    for w in [
        "коза", "лиса", "сова", "рыба", "утка", "муха", "панда",
        "коала", "курица", "улитка", "киви", "лимон", "банан",
        "арбуз", "груша", "яблоко", "молоко", "яйцо", "томат",
        "луна", "вода", "море", "гора", "роза", "радуга", "лупа",
        "книга", "сумка", "кепка", "машина", "ракета", "такси",
        "робот", "подарок", "шарик",
    ]
}

# syllables of the Russian words that are not consonant + vowel: key -> spoken text.
# On CLOSED ones a stress mark makes the voice spell letters ("а́р" -> "а, эр").
# OPEN ones use the final "т" that is cut off later.
RU_EXTRA_SYL = {
    "ут": "ут", "пан": "пан", "ца": "цат", "лит": "лит",
    "мон": "мон", "нан": "нан", "ар": "ар", "буз": "буз",
    "гру": "грут", "яб": "яб", "яй": "яй", "цо": "цот",
    "мат": "мат", "ре": "рет", "кни": "книт", "сум": "сум",
    "кеп": "кеп", "ке": "кет", "так": "так", "бот": "бот",
    "рок": "рок", "рик": "рик",
}

RU_PHRASES = {
    "praise_1": "Молодец!",
    "praise_2": "Умница!",
    "praise_3": "Ура!",
    "praise_4": "Отлично!",
    "praise_5": "Здорово!",
    "praise_6": "Ты чемпион!",
    "retry_1": "Почти! Попробуй ещё.",
    "retry_2": "Попробуй ещё раз!",
    "retry_3": "Послушай внимательно.",
    "instr_listen": "Нажми на слог, который слышишь!",
    "instr_build": "Собери слово!",
    "instr_first": "С какого слога начинается?",
    "instr_match": "Послушай и найди картинку!",
    "celebrate": "Пять звёзд! Ура!",
    "welcome": "Привет! Я Дино! Поиграем в слоги?",
    "hint": "Смотри! Нажми сюда!",
    "instr_river": "Поймай нужный слог в реке!",
}

# letters of the file names (MUST match ClipFiles.java)
TRANSLIT = {
    "а": "a", "б": "b", "в": "v", "г": "g", "д": "d", "е": "e", "ё": "yo",
    "ж": "zh", "з": "z", "и": "i", "й": "j", "к": "k", "л": "l", "м": "m",
    "н": "n", "о": "o", "п": "p", "р": "r", "с": "s", "т": "t", "у": "u",
    "ф": "f", "х": "h", "ц": "c", "ч": "ch", "ш": "sh", "щ": "sch", "ъ": "",
    "ы": "y", "ь": "", "э": "e", "ю": "yu", "я": "ya",
}


def translit(s):
    return "".join(TRANSLIT.get(ch, ch) for ch in s)


def ru_jobs():
    # consonant + vowel, spoken closed ("мот."); tools/cut_ru_t.py cuts the "т"
    for c in RU_CONS:
        for v in RU_VOW:
            if c + v in RU_SKIP:
                continue
            yield (f"syl_{translit(c + v)}", f"{c}{v}т.", "-25%", "+15Hz")
    # single vowels
    for v in RU_VOW:
        yield (f"syl_{translit(v)}", f"{v}{STRESS}.", "-25%", "+15Hz")
    # the other syllables
    for key, text in RU_EXTRA_SYL.items():
        yield (f"syl_{translit(key)}", f"{text}.", "-25%", "+15Hz")
    # whole words
    for w, stressed in RU_WORDS.items():
        yield (f"word_{translit(w)}", f"{stressed}.", "-15%", "+10Hz")
    # phrases
    for key, text in RU_PHRASES.items():
        yield (key, text, "+0%", "+12Hz")


def jobs():
    # consonant + vowel, slowed down
    for c in CONS:
        for v in VOW:
            s = c + v
            yield (f"syl_{s}", f"{c}{ACCENT[v]}.", "-25%", "+15Hz")
    # single vowels
    for v in VOW:
        yield (f"syl_{v}", f"{v}.", "-25%", "+15Hz")
    # the other syllables
    for key, text in EXTRA_SYL.items():
        yield (f"syl_{key}", f"{text}.", "-25%", "+15Hz")
    # whole words
    for w in WORDS:
        yield (f"word_{w}", f"{w}.", "-15%", "+10Hz")
    # phrases
    for key, text in PHRASES.items():
        yield (key, text, "+0%", "+12Hz")


async def synth(name, text, rate, pitch, sem, out_dir=OUT, voice=VOICE):
    path = out_dir / f"{name}.mp3"
    if path.exists() and path.stat().st_size > 500:
        return
    async with sem:
        for attempt in range(3):
            try:
                tts = edge_tts.Communicate(text, voice, rate=rate, pitch=pitch)
                await tts.save(str(path))
                if path.stat().st_size > 500:
                    print(f"ok  {path.relative_to(AUDIO)}")
                    return
            except Exception as e:
                print(f"retry {name}: {e}", file=sys.stderr)
                await asyncio.sleep(1.5 * (attempt + 1))
        print(f"FAIL {name}", file=sys.stderr)


async def main():
    OUT.mkdir(parents=True, exist_ok=True)
    OUT_RU.mkdir(parents=True, exist_ok=True)
    sem = asyncio.Semaphore(4)
    await asyncio.gather(
        *(synth(n, t, r, p, sem) for n, t, r, p in jobs()),
        *(synth(n, t, r, p, sem, OUT_RU, VOICE_RU) for n, t, r, p in ru_jobs()),
    )
    n_it = len(list(OUT.glob("*.mp3")))
    n_ru = len(list(OUT_RU.glob("*.mp3")))
    print(f"\nRecordings: {n_it} Italian, {n_ru} Russian")


if __name__ == "__main__":
    asyncio.run(main())
