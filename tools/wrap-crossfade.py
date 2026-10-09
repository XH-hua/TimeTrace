"""Wrap one `if (empty) ... else ...` body in a Crossfade, re-indenting it properly.

Rewriting 80 lines of Kotlin (with Chinese string literals in them) by hand through an
edit tool is how encoding accidents happen, and doing the re-indent by hand is how brace
mistakes happen. So: the block is located by content anchors, every assumption about the
nesting is asserted, and the file is written back as UTF-8 with its original line endings.

Run: python wrap-crossfade.py <file> <block>   (block = notes | trash)
"""
import io
import sys

JOBS = {
    "notes": dict(
        path=str(__import__("pathlib").Path(__file__).resolve().parents[1] / 'feature-note/src/main/kotlin/com/timetrace/feature/note/NoteListScreen.kt'),
        first="if (notes.isEmpty()) {",
        first_indent=16,
        tail_anchor="    selected?.let { note ->",
        # walking backwards from the anchor: blank line, then the closing braces
        tail_indents=[4, 8, 12, 16, 20],
        opening=[
            "// The empty state and the list are two different screens as far as the eye is",
            "// concerned, and swapping them in one frame is the one place the app visibly",
            "// \"reloads\". This also covers the first frame after the query returns, which is",
            "// when the flash actually happened.",
            "Crossfade(",
            "    targetState = notes.isEmpty(),",
            "    animationSpec = motion.tween(MotionDurations.BASE),",
            "    modifier = Modifier.fillMaxSize(),",
            '    label = "notesBody"',
            ") { empty ->",
        ],
        new_first="if (empty) {",
    ),
    "trash": dict(
        path=str(__import__("pathlib").Path(__file__).resolve().parents[1] / 'feature-note/src/main/kotlin/com/timetrace/feature/note/NoteTrashScreen.kt'),
        first="if (notes.isEmpty()) {",
        first_indent=8,
        tail_anchor="    if (confirmEmpty) {",
        tail_indents=[4, 8],
        opening=[
            "// Restoring the last note leaves an empty page behind; without a fade that reads",
            "// as the screen breaking rather than as the trash being empty.",
            "Crossfade(",
            "    targetState = notes.isEmpty(),",
            "    animationSpec = motion.tween(MotionDurations.BASE),",
            "    modifier = Modifier.fillMaxSize().padding(padding),",
            '    label = "trashBody"',
            ") { empty ->",
        ],
        new_first="if (empty) {",
    ),
}


def indent_of(line):
    return len(line) - len(line.lstrip())


def main(which):
    job = JOBS[which]
    path = job["path"]
    with io.open(path, encoding="utf-8", newline="") as handle:
        raw = handle.read()
    crlf = "\r\n" in raw
    lines = raw.replace("\r\n", "\n").split("\n")

    starts = [i for i, l in enumerate(lines) if l.strip() == job["first"]]
    assert len(starts) == 1, "expected exactly one %r, found %r" % (job["first"], starts)
    start = starts[0]
    assert indent_of(lines[start]) == job["first_indent"], (
        "unexpected indent %d at line %d" % (indent_of(lines[start]), start + 1)
    )

    anchors = [i for i, l in enumerate(lines) if l == job["tail_anchor"]]
    assert len(anchors) == 1, "expected exactly one tail anchor, found %r" % (anchors,)
    anchor = anchors[0]

    # Walk back over the blank line and the closing braces, checking the nesting we expect.
    cursor = anchor - 1
    assert lines[cursor].strip() == "", "the line before the tail anchor is not blank"
    cursor -= 1
    for want in job["tail_indents"]:
        assert lines[cursor].strip() == "}", "expected a closing brace at line %d" % (cursor + 1)
        assert indent_of(lines[cursor]) == want, (
            "line %d closes at indent %d, expected %d" % (cursor + 1, indent_of(lines[cursor]), want)
        )
        cursor -= 1
    end = cursor + 1  # the outermost of the closing braces = the end of the if/else
    assert start < end, "block start %d is not before its end %d" % (start, end)

    body = lines[start:end + 1]
    body[0] = " " * (job["first_indent"] + 4) + job["new_first"]
    body = [("    " + l) if l.strip() else l for l in body]

    pad = " " * job["first_indent"]
    out = (
        lines[:start]
        + [pad + o for o in job["opening"]]
        + body
        + [pad + "}"]
        + lines[end + 1:]
    )
    text = "\n".join(out)
    if crlf:
        text = text.replace("\n", "\r\n")
    with io.open(path, "w", encoding="utf-8", newline="") as handle:
        handle.write(text)

    print("wrapped %s: lines %d..%d re-indented, crlf=%s" % (path, start + 1, end + 1, crlf))


if __name__ == "__main__":
    main(sys.argv[1])
