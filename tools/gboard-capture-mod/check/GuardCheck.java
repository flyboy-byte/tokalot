import app.tokalot.capture.extension.CaptureGuard;
import app.tokalot.capture.extension.CaptureLog;
import java.io.File;
import java.nio.file.Files;

/** Plain-JVM check: javac + java, no Android SDK. Exits non-zero on failure. */
public class GuardCheck {
    static int fails = 0;
    static void eq(Object exp, Object got, String what) {
        if (!exp.equals(got)) { fails++; System.out.println("FAIL " + what + ": expected " + exp + " got " + got); }
        else System.out.println("ok   " + what);
    }
    public static void main(String[] a) throws Exception {
        int TEXT = 1;
        eq(true,  CaptureGuard.allowField(TEXT, 0), "plain text allowed");
        eq(true,  CaptureGuard.allowField(TEXT | 0x4000 | 0x8000, 0), "text + caps + autocorrect flags allowed");
        eq(true,  CaptureGuard.allowField(TEXT | 0x40, 0), "short message allowed");
        eq(false, CaptureGuard.allowField(TEXT | 0x80, 0), "password skipped");
        eq(false, CaptureGuard.allowField(TEXT | 0x90, 0), "visible password skipped");
        eq(false, CaptureGuard.allowField(TEXT | 0xe0, 0), "web password skipped");
        eq(false, CaptureGuard.allowField(TEXT | 0x20, 0), "email skipped");
        eq(false, CaptureGuard.allowField(TEXT | 0xd0, 0), "web email skipped");
        eq(false, CaptureGuard.allowField(TEXT | 0x10, 0), "URL skipped");
        eq(false, CaptureGuard.allowField(TEXT | 0x60, 0), "person name skipped");
        eq(false, CaptureGuard.allowField(TEXT | 0x70, 0), "postal address skipped");
        eq(false, CaptureGuard.allowField(2, 0), "number skipped");
        eq(false, CaptureGuard.allowField(2 | 0x10, 0), "number password skipped");
        eq(false, CaptureGuard.allowField(3, 0), "phone skipped");
        eq(false, CaptureGuard.allowField(4, 0), "datetime skipped");
        eq(false, CaptureGuard.allowField(TEXT, 0x1000000), "no-personalized-learning (incognito) skipped");
        eq("Aaaaa", CaptureGuard.shape("Hello"), "shape letters");
        eq("aa_a", CaptureGuard.shape("it's"), "shape apostrophe");
        eq("nnn", CaptureGuard.shape("123"), "shape digits");
        eq("hello", CaptureGuard.trailingWord("say hello "), "trailing word after space");
        eq("don't", CaptureGuard.trailingWord("I don't,"), "trailing word with apostrophe");
        eq("", CaptureGuard.trailingWord("  "), "no word");
        eq("kept", CaptureGuard.outcome("teh", "teh"), "outcome kept");
        eq("changed", CaptureGuard.outcome("teh", "the"), "outcome changed");
        eq("none", CaptureGuard.outcome("teh", ""), "outcome none");

        eq("abandoned", CaptureGuard.endKind(1, 0, "a", "prev"), "deleting a 1-letter word is abandoned, not changed");
        eq("kept", CaptureGuard.endKind(3, 4, "teh", "teh"), "commit kept");
        eq("changed", CaptureGuard.endKind(3, 4, "teh", "the"), "commit changed");

        File d = Files.createTempDirectory("capcheck").toFile();
        File dir = new File(d, "capture");
        CaptureLog log = new CaptureLog(dir, 7);
        long now = System.currentTimeMillis();
        log.event(now, "commit", "outcome", "kept", "typedLen", 5);
        log.event(now - 10L * 86_400_000L, "commit", "outcome", "old");
        eq(2, dir.listFiles().length, "two day files written");
        eq(1, log.purgeOld(now), "old file purged");
        eq(1, dir.listFiles().length, "one file left");
        String line = Files.readAllLines(dir.listFiles()[0].toPath()).get(0);
        eq(true, line.startsWith("{\"t\":" + now + ",\"e\":\"commit\",\"outcome\":\"kept\",\"typedLen\":5}"), "json line shape: " + line);
        log.wipe();
        eq(0, dir.listFiles().length, "wipe deletes all");
        System.exit(fails == 0 ? 0 : 1);
    }
}
