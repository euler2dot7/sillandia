#!/usr/bin/env python3
# SPDX-License-Identifier: GPL-3.0-or-later
"""Plays every game on a connected phone or tablet (or emulator) by touch.

    tests/device/drive.py <adb-serial> [it|ru|en]

Needs a DEBUG build installed: debug builds write each round and its right
answer to the log (tag "Sillandia"), which is how this script knows what to
touch. It checks the rules a child would meet: listen-first gating, the
lockout after a mistake, the hint after two mistakes, a star only at the
first try, drag-and-drop in "build", the moving river, the five-star party,
and that stars and the chosen language are saved.
"""
import html, re, subprocess, sys, time

PKG = "it.golovchenko.sillandia"
ACTIVITY = "/it.sillabe.sillandia.ui.MainActivity"
PARENTS = {"it": "Per i genitori", "ru": "Для родителей", "en": "For parents"}
LANGUAGES = {"it": "Italiano", "ru": "Русский", "en": "English"}
CARDS = {"it": ["Ascolta", "Costruisci", "Indovina", "Trova", "Fiume"],
         "ru": ["Слушай", "Собери", "Угадай", "Найди", "Река"],
         "en": ["Listen", "Build", "Guess", "Find", "River"]}


class Device:
    def __init__(self, serial):
        self.serial = serial
        self.failures = []

    def adb(self, *args, text=True):
        try:
            return subprocess.run(["adb", "-s", self.serial, *args], capture_output=True, text=text,
                                  timeout=60).stdout
        except subprocess.TimeoutExpired:
            sys.exit("the device %s stopped answering (adb %s)" % (self.serial, " ".join(args[:3])))

    def tap(self, x, y):
        self.adb("shell", "input", "tap", str(int(x)), str(int(y)))

    def swipe(self, x1, y1, x2, y2, ms=700):
        self.adb("shell", "input", "swipe", *(str(int(v)) for v in (x1, y1, x2, y2, ms)))

    def key(self, name):
        self.adb("shell", "input", "keyevent", name)

    def state(self):
        """The newest round line of the debug log, as a dict."""
        lines = [l for l in self.adb("logcat", "-d", "-s", "Sillandia:D").splitlines() if "mode=" in l]
        if not lines:
            return {}
        fields = dict(f.split("=", 1) for f in ("mode=" + lines[-1].split("mode=", 1)[1]).split(" ") if "=" in f)
        for k in ("stars", "mistakes", "hint"):
            fields[k] = int(fields[k])
        for k in ("input", "locked"):
            fields[k] = fields[k] == "true"
        return fields

    def wait(self, what, condition, timeout=30):
        end = time.time() + timeout
        while time.time() < end:
            s = self.state()
            if s and condition(s):
                return s
            time.sleep(0.3)
        self.fail("timed out waiting for " + what + "; state " + str(self.state()))
        return self.state()

    def nodes(self):
        """[(content-desc, left, top, right, bottom)] for everything on screen."""
        xml = ""
        for _ in range(4):
            if "dumped" in self.adb("shell", "uiautomator", "dump", "/sdcard/u.xml"):
                xml = self.adb("exec-out", "cat", "/sdcard/u.xml")
                break
        found = []
        for m in re.finditer(r'content-desc="([^"]*)"[^>]*bounds="\[(-?\d+),(-?\d+)\]\[(-?\d+),(-?\d+)\]"', xml):
            if m.group(1):
                found.append((html.unescape(m.group(1)),) + tuple(int(g) for g in m.groups()[1:]))
        return found

    def find(self, desc, lowest=True):
        """Centre of the node with this description; the lowest on screen when several match."""
        matches = [n for n in self.nodes() if n[0] == desc]
        if not matches:
            return None
        n = max(matches, key=lambda n: n[2]) if lowest else matches[0]
        return ((n[1] + n[3]) / 2, (n[2] + n[4]) / 2)

    def wait_home(self, first_card, timeout=60):
        """The first start after an installation can be slow: wait for the home screen, then for it to settle."""
        end = time.time() + timeout
        while self.find(first_card) is None and time.time() < end:
            time.sleep(0.5)
        else:
            if self.find(first_card) is None:
                self.shot("/tmp/sillandia_no_home.png")
                self.fail("no home screen; in front: " + self.adb("shell", "dumpsys window | grep mCurrentFocus").strip())
        time.sleep(1)

    def tap_desc(self, desc):
        at = self.find(desc)
        if at is None:
            self.fail("nothing on screen described as " + repr(desc))
            return False
        self.tap(*at)
        return True

    def check(self, ok, what):
        print(("  ok    " if ok else "  FAIL  ") + what)
        if not ok:
            self.failures.append(what)

    def fail(self, what):
        self.check(False, what)

    def shot(self, path):
        open(path, "wb").write(self.adb("exec-out", "screencap", "-p", text=False))


def open_game(d, lang, index):
    d.adb("logcat", "-c")
    d.tap_desc(CARDS[lang][index])
    return d.wait("the task to finish", lambda s: s["input"] and not s["locked"])


def go_home(d):
    d.tap_desc("🏡")
    time.sleep(2.5)


def choice_game(d, lang, index, name, wrong_first=True):
    """Listen, First and Match: three tiles, one right."""
    print(name)
    s = open_game(d, lang, index)
    d.check(s["mode"] == name, "opened " + name)

    # A touch while the task is spoken must do nothing. Looking at the screen is slow, so
    # remember where the three tiles are, start a fresh game and tap all three at once.
    first = d.nodes()
    ys0 = {n[0]: n[2] for n in first}
    spots = [((n[1] + n[3]) / 2, (n[2] + n[4]) / 2) for n in first
             if n[0] != "Dino" and abs(n[2] - ys0.get(s["answer"], -999)) < 40]
    go_home(d)
    d.adb("logcat", "-c")
    d.tap_desc(CARDS[lang][index])
    time.sleep(0.5)
    for at in spots:
        d.tap(*at)
    after = d.state()
    if after and not after["input"]:   # still speaking after the taps: they all fell inside the task
        d.check(after["stars"] == 0 and after["mistakes"] == 0 and not after["locked"],
                "touches while the task is spoken are ignored")
    else:
        print("  skip  task ended before the early touches could be checked")
        go_home(d)
        d.adb("logcat", "-c")
        d.tap_desc(CARDS[lang][index])
    s = d.wait("the task to finish", lambda s: s["input"] and not s["locked"])

    labels = [n[0] for n in d.nodes()]
    wrong = [l for l in labels if l not in (s["answer"], "🏡", "🔊", "👂", "Dino") and not l.startswith("⭐")]
    # First: hidden chips share labels with the word; keep only labels that are tiles (lowest row).
    ys = {n[0]: n[2] for n in d.nodes()}
    row = max(ys.values()) if ys else 0
    tiles = [n for n in d.nodes() if n[0] != "Dino" and abs(n[2] - ys.get(s["answer"], row)) < 40]
    wrong = [n[0] for n in tiles if n[0] != s["answer"]]
    d.check(len(tiles) == 3, "three choices on one row (%d found)" % len(tiles))

    # Positions are looked up beforehand: on a busy machine a lookup can outlast the freeze.
    at = {n[0]: ((n[1] + n[3]) / 2, (n[2] + n[4]) / 2) for n in tiles}
    item = s["item"]
    d.tap(*at[wrong[0]])
    time.sleep(0.5)
    locked = d.state()
    d.check(locked["mistakes"] == 1 and locked["locked"], "a wrong touch counts and freezes the board")
    d.tap(*at[s["answer"]])  # during the lockout: must be ignored
    s2 = d.wait("the board to unfreeze", lambda s: not s["locked"] and s["mistakes"] == 1, 25)
    d.check(s2["item"] == item and s2["hint"] == -1, "touch during the freeze ignored; no hint after one mistake")
    d.tap_desc(wrong[1])
    s3 = d.wait("the hint", lambda s: not s["locked"] and s["mistakes"] == 2, 30)
    d.check(s3["hint"] >= 0, "after two mistakes the right tile is hinted")
    d.tap_desc(s["answer"])
    s4 = d.wait("the next round", lambda s: s["item"] != item and s["input"], 40)
    d.check(s4["stars"] == 0, "no star for a round with mistakes")

    for n in range(1, 6):
        item = s4["item"]
        d.tap_desc(s4["answer"])
        if n == 5:
            time.sleep(3.5)
            d.shot("/tmp/sillandia_party_%s.png" % name)
        s4 = d.wait("round %d to end" % n, lambda s: s["item"] != item and s["input"], 50)
        d.check(s4["stars"] == n, "first-try answer %d gives star %d" % (n, n))
    go_home(d)


def build_game(d, lang):
    print("build")
    s = open_game(d, lang, 1)
    d.check(s["mode"] == "build", "opened build")
    item = s["item"]

    def pieces_and_slots():
        nodes = [n for n in d.nodes() if n[0] not in ("🏡", "🔊", "Dino") and not n[0].startswith("⭐")]
        rows = sorted(set(n[2] for n in nodes))
        # rows from the top: bubble, slots, pieces (pieces may wrap onto more rows)
        slot_y = rows[1]
        slots = [n for n in nodes if abs(n[2] - slot_y) < 30]
        pieces = [n for n in nodes if n[2] > slot_y + 60]
        return pieces, slots

    def centre(n):
        return ((n[1] + n[3]) / 2, (n[2] + n[4]) / 2)

    pieces, slots = pieces_and_slots()
    right = [p for p in pieces if p[0] == s["answer"]]
    wrong = [p for p in pieces if p[0] != s["answer"]]
    d.check(len(right) >= 1 and len(slots) >= 2, "pieces and slots are on screen")

    d.tap(*centre(right[0]))
    time.sleep(1.5)
    d.check(d.state()["answer"] == s["answer"], "touching a piece only says it, it is not placed")

    if wrong:
        empty = [x for x in slots if x[0] == "·"]
        d.swipe(*centre(wrong[0]), *centre(empty[-1]))
        s1 = d.wait("the wrong drop to register", lambda s: s["mistakes"] == 1, 10)
        d.check(s1["answer"] == s["answer"], "a wrong piece dropped on a slot is a mistake and is not placed")
        d.wait("the board to unfreeze", lambda s: not s["locked"], 25)

    def finish_word(s):
        item = s["item"]
        for _ in range(8):
            s = d.state()
            if s["item"] != item or s["locked"]:
                break
            pieces, slots = pieces_and_slots()
            empty = [x for x in slots if x[0] == "·"]
            if not empty:
                break
            placed = False
            for p in [p for p in pieces if p[0] == s["answer"]]:
                # any empty slot accepts: drop on the LAST one to prove no aiming is needed
                d.swipe(*centre(p), *centre(empty[-1]))
                time.sleep(1.0)
                now = d.state()
                if now["answer"] != s["answer"] or now["item"] != item or now["locked"]:
                    placed = True
                    break
            if not placed:
                d.fail("could not place " + s["answer"])
                break
        return d.wait("the next word", lambda s: s["item"] != item and s["input"], 60)

    s2 = finish_word(d.state())
    d.check(s2["stars"] == (0 if wrong else 1), "word completed by dragging; no star after the mistake")
    s3 = finish_word(s2)
    d.check(s3["stars"] == s2["stars"] + 1, "a word built without mistakes gives a star")
    go_home(d)


def river_game(d, lang):
    print("river")
    s = open_game(d, lang, 4)
    d.check(s["mode"] == "river", "opened river")
    # The river never stands still, so the screen cannot be read the usual way; debug
    # builds write where every tile is, and how fast it moves, a few times a second.
    def fresh():
        """{label: (x, y, speed)} plus the river's left and right edge, from a line just written."""
        def last():
            lines = [l for l in d.adb("logcat", "-d", "-s", "Sillandia:D").splitlines() if " river " in l]
            return lines[-1] if lines else None
        old = last()
        end = time.time() + 5
        while time.time() < end:
            line = last()
            if line and line != old:
                tiles, span = {}, (0, 0)
                for part in line.split(" river ", 1)[1].split(" "):
                    f = part.split(":")
                    if f[0] == "span":
                        span = (int(f[1]), int(f[2]))
                    else:
                        tiles.setdefault(f[0], (int(f[1]), int(f[2]), int(f[3])))
                return tiles, span
        return {}, (0, 0)

    tiles, span = fresh()
    d.check(len(tiles) >= 5, "syllables are on the river (%d different)" % len(tiles))
    moving = [t for t in tiles.values() if t[2] != 0]
    d.check(len(moving) == len(tiles) and any(t[2] > 0 for t in moving) and any(t[2] < 0 for t in moving),
            "every one is drifting, some one way and some the other")

    def catch(label, tries=20):
        """Taps a moving tile where it will be when the tap lands."""
        for _ in range(tries):
            tiles, span = fresh()
            if label not in tiles:
                return False
            x, y, speed = tiles[label]
            x += speed * 0.2
            if x < span[0] + 90 or x > span[1] - 90:   # near an edge, half hidden: wait for it
                time.sleep(1)
                continue
            before = d.state()
            d.tap(x, y)
            time.sleep(0.7)
            if d.state() != before:
                return True
        return False

    item = s["item"]
    d.check(catch(s["answer"]), "caught the right syllable while it was moving")
    s2 = d.wait("the next round", lambda s: s["item"] != item and s["input"], 40)
    d.check(s2.get("stars") == 1, "catching it at the first try gives a star")
    tiles, span = fresh()
    others = [l for l in tiles if l != s2["answer"]]
    d.check(bool(others) and catch(others[0]), "caught a wrong syllable")
    s3 = d.wait("the wrong catch to register", lambda s: s["mistakes"] == 1, 10)
    d.check(s3.get("item") == s2["item"] and s3.get("stars") == 1,
            "catching a wrong syllable is a mistake, the round goes on")
    d.wait("the board to unfreeze", lambda s: not s["locked"], 25)
    d.key("BACK")
    time.sleep(2.5)
    d.check(d.find(CARDS[lang][0]) is not None, "Back inside a game returns to the home screen")


def home_language(d):
    """The language of the home screen in front, or None."""
    shown = {n[0] for n in d.nodes()}
    return next((l for l in CARDS if CARDS[l][0] in shown), None)


def other_language(lang):
    return "ru" if lang == "it" else "it"


def choose_language(d, lang):
    """On the parents' page: switches to another language and back, and ends in `lang`."""
    for choice in (other_language(lang), lang):
        d.tap_desc(LANGUAGES[choice])
        time.sleep(1.5)
        d.check(d.find(LANGUAGES[choice]) is not None, "the parents' page stays open after choosing " + LANGUAGES[choice])


def main():
    serial = sys.argv[1]
    lang = sys.argv[2] if len(sys.argv) > 2 else "it"
    d = Device(serial)
    d.adb("shell", "am", "force-stop", PKG)
    d.adb("shell", "pm", "clear", PKG)
    d.adb("shell", "am", "start", "-n", PKG + ACTIVITY)
    end = time.time() + 60
    while home_language(d) is None and time.time() < end:
        time.sleep(0.5)
    time.sleep(1)
    print("parents")
    start = home_language(d)
    device = d.adb("shell", "getprop persist.sys.locale; getprop ro.product.locale").split()
    expected = device[0][:2] if device and device[0][:2] in CARDS else "en"
    d.check(start == expected, "the first start follows the device's language (%s: %s)" % (device[:1], start))
    d.tap_desc(PARENTS[start])
    time.sleep(2)
    d.check(home_language(d) is None and d.find("🏡") is not None, "the parents' page opens")
    choose_language(d, lang)
    d.key("BACK")
    time.sleep(2)
    d.check(home_language(d) == lang, "Back on the parents' page returns to the home screen, in the chosen language")

    choice_game(d, lang, 0, "listen")
    build_game(d, lang)
    choice_game(d, lang, 2, "first")
    choice_game(d, lang, 3, "match")
    river_game(d, lang)

    print("progress")
    time.sleep(1.5)
    pill = [n[0] for n in d.nodes() if n[0].startswith("⭐ ")]
    d.check(bool(pill), "home screen shows the star total " + (pill[0] if pill else ""))
    total = int(pill[0].split()[1]) if pill else -1
    d.key("KEYCODE_HOME")
    time.sleep(2.5)
    saved = d.adb("shell", "run-as", PKG, "cat", "shared_prefs/progress.xml")
    m = re.search(r'name="totalStars" value="(\d+)"', saved)
    d.check(m is not None and int(m.group(1)) == total, "stars saved when the app goes to the background")
    d.check(lang + "/" in saved.replace("\\/", "/"), "mistakes saved per item for spaced repetition")
    d.adb("shell", "am", "force-stop", PKG)
    d.adb("shell", "am", "start", "-n", PKG + ACTIVITY)
    d.wait_home(CARDS[lang][0])
    again = [n[0] for n in d.nodes() if n[0].startswith("⭐ ")]
    d.check(again == pill, "star total is back after restarting the app")
    d.check(home_language(d) == lang, "the chosen language is back after restarting the app")
    crashes = [l for l in d.adb("logcat", "-d").splitlines() if "FATAL EXCEPTION" in l]
    d.check(not crashes, "no crash in the log")

    print("\n%s: %s" % (serial, "ALL OK" if not d.failures else "%d FAILED" % len(d.failures)))
    sys.exit(1 if d.failures else 0)


if __name__ == "__main__":
    main()
