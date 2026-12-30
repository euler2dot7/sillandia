#!/usr/bin/env python3
# SPDX-License-Identifier: GPL-3.0-or-later
"""Plays the games on an Android TV (or TV emulator) with remote keys only.

    tests/device/drive_tv.py <adb-serial> [it|ru|en]

Needs a DEBUG build installed (see drive.py). No touch event is ever sent:
everything is done with the D-pad, OK and Back, the way a child on the sofa
would do it.
"""
import sys, time, re, html
from drive import Device, PKG, ACTIVITY, CARDS, PARENTS, LANGUAGES, home_language, other_language

LANG = sys.argv[2] if len(sys.argv) > 2 else "it"


def focused(d):
    """(description, centre x, centre y) of the view that has the remote's focus, or None."""
    d.adb("shell", "uiautomator", "dump", "/sdcard/u.xml")
    xml = d.adb("exec-out", "cat", "/sdcard/u.xml")
    for node in re.findall(r"<node[^>]*>", xml):
        if 'focused="true"' in node:
            desc = re.search(r'content-desc="([^"]*)"', node)
            b = re.search(r'bounds="\[(-?\d+),(-?\d+)\]\[(-?\d+),(-?\d+)\]"', node)
            if desc and b and desc.group(1):
                l, t, r, bt = (int(g) for g in b.groups())
                return (html.unescape(desc.group(1)), (l + r) / 2, (t + bt) / 2)
    return None


def focus_to(d, desc, lowest=True, tries=12):
    """Walks the focus to the view described as `desc`, one key at a time."""
    before, sideways = None, False
    for _ in range(tries):
        at = focused(d)
        target = d.find(desc, lowest)
        if target is None:
            return False
        if at and at[0] == desc and abs(at[1] - target[0]) < 60 and abs(at[2] - target[1]) < 60:
            return True
        if at is None:
            d.key("DPAD_DOWN")
            continue
        dx, dy = target[0] - at[1], target[1] - at[2]
        stuck = at == before          # the last key moved nothing: try the other way
        before = at
        sideways = (not sideways) if stuck else abs(dy) <= 60
        if sideways and abs(dx) > 30:
            d.key("DPAD_RIGHT" if dx > 0 else "DPAD_LEFT")
        else:
            d.key("DPAD_DOWN" if dy > 0 else "DPAD_UP")
        time.sleep(0.25)
    return False


def ok(d):
    d.key("DPAD_CENTER")


def open_game(d, index):
    d.adb("logcat", "-c")
    d.check(focus_to(d, CARDS[LANG][index]), "focus reaches the card " + CARDS[LANG][index])
    ok(d)
    return d.wait("the task to finish", lambda s: s["input"] and not s["locked"])


def back_home(d):
    d.key("BACK")
    time.sleep(2.5)
    d.check(d.find(CARDS[LANG][0]) is not None, "Back inside a game returns to the home screen")


def choice_game(d, index, name):
    print(name)
    s = open_game(d, index)
    d.check(s["mode"] == name, "opened " + name + " with OK")
    at = focused(d)
    d.check(at is not None, "a tile has the focus when the round starts (%s)" % (at[0] if at else "none"))

    item = s["item"]
    d.check(focus_to(d, s["answer"]), "focus reaches the right tile")
    ok(d)
    s2 = d.wait("the next round", lambda s: s["item"] != item and s["input"], 50)
    d.check(s2["stars"] == 1, "right answer with the remote gives a star")

    tiles = [n for n in d.nodes() if n[0] not in ("🏡", "🔊", "👂", "Dino") and not n[0].startswith("⭐")]
    row = max(n[2] for n in tiles)
    wrong = [n[0] for n in tiles if abs(n[2] - row) < 40 and n[0] != s2["answer"]]
    d.check(focus_to(d, wrong[0]), "focus reaches a wrong tile")
    ok(d)
    s3 = d.wait("the mistake to register", lambda s: s["mistakes"] == 1, 10)
    d.check(s3["item"] == s2["item"], "wrong answer with the remote is a mistake, the round goes on")
    d.wait("the board to unfreeze", lambda s: not s["locked"], 25)

    d.check(focus_to(d, "🔊", lowest=False), "focus reaches the 'say it again' button")
    back_home(d)


def build_game(d):
    print("build")
    s = open_game(d, 1)
    d.check(s["mode"] == "build", "opened build with OK")
    item = s["item"]
    for step in range(6):
        s = d.state()
        if s["item"] != item or s["locked"]:
            break
        answer = s["answer"]
        if not focus_to(d, answer):
            d.fail("focus cannot reach the piece " + answer)
            break
        ok(d)
        time.sleep(1.3)
        after_one = d.state()
        if step == 0:
            d.check(after_one["answer"] == answer and after_one["mistakes"] == 0,
                    "first OK picks the piece up and says it, without placing it")
        ok(d)
        time.sleep(1.3)
        after_two = d.state()
        if after_two["answer"] == answer and after_two["item"] == item and not after_two["locked"]:
            # the focused piece was the used twin of a double syllable: move on to the other one
            d.key("DPAD_RIGHT")
            ok(d)
            time.sleep(1.2)
            ok(d)
            time.sleep(1.2)
        elif step == 0:
            d.check(True, "second OK places the piece")
    s2 = d.wait("the next word", lambda s: s["item"] != item and s["input"], 60)
    d.check(s2["stars"] == 1, "a word built with the remote gives a star")
    back_home(d)


def river_game(d):
    print("river")
    s = open_game(d, 4)
    d.check(s["mode"] == "river", "opened river with OK")

    def focused_tile():
        """Label of the drifting tile that has the focus (the river cannot be read as a screen)."""
        lines = [l for l in d.adb("logcat", "-d", "-s", "Sillandia:D").splitlines() if " river " in l]
        for part in (lines[-1].split(" river ", 1)[1].split(" ") if lines else []):
            if part.endswith(":focus"):
                return part.split(":")[0]
        return None

    time.sleep(0.6)
    d.check(focused_tile() is not None, "a drifting tile has the focus when the round starts")
    item, seen, caught = s["item"], set(), False
    for key in ["DPAD_RIGHT"] * 3 + ["DPAD_DOWN"] + ["DPAD_RIGHT"] * 2 + ["DPAD_DOWN"] + ["DPAD_RIGHT"] * 2 + ["DPAD_UP"] * 2 + ["DPAD_LEFT"] * 3:
        at = focused_tile()
        seen.add(at)
        if at == s["answer"]:
            ok(d)
            now = d.wait("the catch", lambda s: s["locked"] or s["item"] != item, 10)
            caught = now.get("mistakes") == 0
            break
        d.key(key)
        time.sleep(0.5)
    # When the tile focused at the start is already the answer, there is nothing to walk over.
    d.check(len(seen) >= 3 or (caught and len(seen) == 1),
            "the focus walks over the drifting tiles (%d visited)" % len(seen))
    d.check(caught, "the right syllable can be focused and caught while it drifts")
    back_home(d)


def main():
    d = Device(sys.argv[1])
    d.adb("shell", "am", "force-stop", PKG)
    d.adb("shell", "pm", "clear", PKG)
    d.key("HOME")  # so that Back from the app leads to the TV's own home screen
    time.sleep(2)
    d.adb("shell", "am", "start", "-a", "android.intent.action.MAIN", "-c",
          "android.intent.category.LEANBACK_LAUNCHER", "-n", PKG + ACTIVITY)
    end = time.time() + 60
    while home_language(d) is None and time.time() < end:
        time.sleep(0.5)
    time.sleep(1)
    print("parents")
    start = home_language(d)
    d.check(start is not None and focus_to(d, PARENTS[start]), "focus reaches the parents' button")
    ok(d)
    time.sleep(2)
    for choice in (other_language(LANG), LANG):
        d.check(focus_to(d, LANGUAGES[choice]), "focus reaches " + LANGUAGES[choice])
        ok(d)
        time.sleep(1.5)
        at = focused(d)
        d.check(at is not None and at[0] == LANGUAGES[choice], "the chosen language keeps the focus")
    d.key("BACK")
    d.wait_home(CARDS[LANG][0])
    print("home")
    at = focused(d)
    d.check(at is not None and at[0] == CARDS[LANG][0], "the first game card has the focus at start")
    d.check(len([n for n in d.nodes() if n[0] in CARDS[LANG]]) == 5, "five game cards in view")

    choice_game(d, 0, "listen")
    build_game(d)
    choice_game(d, 2, "first")
    choice_game(d, 3, "match")
    river_game(d)

    print("leaving")
    d.key("BACK")
    time.sleep(3)
    front = d.adb("shell", "dumpsys", "activity", "activities")
    resumed = re.findall(r"(?:mResumedActivity|topResumedActivity)[^\n]*", front)
    d.check(bool(resumed) and " " + PKG + "/" not in resumed[0], "Back on the home screen leaves the app at once")
    crashes = [l for l in d.adb("logcat", "-d").splitlines() if "FATAL EXCEPTION" in l]
    d.check(not crashes, "no crash in the log")

    print("\n%s: %s" % (sys.argv[1], "ALL OK" if not d.failures else "%d FAILED" % len(d.failures)))
    sys.exit(1 if d.failures else 0)


if __name__ == "__main__":
    main()
