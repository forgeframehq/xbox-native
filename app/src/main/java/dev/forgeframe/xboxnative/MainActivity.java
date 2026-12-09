package dev.forgeframe.xboxnative;

import android.app.Activity;
import android.content.Intent;
import android.graphics.Color;
import android.graphics.Typeface;
import android.net.Uri;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.os.ParcelFileDescriptor;
import android.view.Gravity;
import android.view.View;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.ScrollView;
import android.widget.TextView;

import java.io.File;
import java.io.FileInputStream;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.channels.FileChannel;
import java.nio.file.Files;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * Xbox Native 0.1: pick an Xbox 360 disc image, identify the game from its
 * default.xex, and save that file so a game profile can be made from it.
 * The full builder (game library, build kits, on-device Build) grows from here.
 */
public final class MainActivity extends Activity {
    private static final int PICK_ISO = 1, SAVE_XEX = 2;

    private final ExecutorService worker = Executors.newSingleThreadExecutor();
    private final Handler main = new Handler(Looper.getMainLooper());
    private TextView status, details;
    private Button pick, save;
    private ProgressBar busy;
    private DiscScanner.Result result;

    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        int pad = dp(20);
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(pad, pad, pad, pad);
        root.setBackgroundColor(Color.BLACK);

        TextView title = text("Xbox Native", 28, Color.WHITE);
        title.setTypeface(Typeface.DEFAULT_BOLD);
        root.addView(title);
        root.addView(text("Native Android builds of Xbox 360 games you own. Version " + BuildConfig.VERSION_NAME, 14, 0xFF9E9E9E));

        pick = button("Choose Xbox 360 ISO");
        pick.setOnClickListener(v -> {
            Intent i = new Intent(Intent.ACTION_OPEN_DOCUMENT);
            i.addCategory(Intent.CATEGORY_OPENABLE);
            i.setType("*/*");
            startActivityForResult(i, PICK_ISO);
        });
        root.addView(pick);

        busy = new ProgressBar(this);
        busy.setVisibility(View.GONE);
        root.addView(busy);

        status = text("Pick a disc image (.iso) of your own Xbox 360 game.", 18, Color.WHITE);
        root.addView(status);
        details = text("", 14, 0xFFBDBDBD);
        details.setTypeface(Typeface.MONOSPACE);
        details.setTextIsSelectable(true);
        root.addView(details);

        save = button("Save default.xex");
        save.setVisibility(View.GONE);
        save.setOnClickListener(v -> {
            Intent i = new Intent(Intent.ACTION_CREATE_DOCUMENT);
            i.addCategory(Intent.CATEGORY_OPENABLE);
            i.setType("application/octet-stream");
            i.putExtra(Intent.EXTRA_TITLE, suggestedName());
            startActivityForResult(i, SAVE_XEX);
        });
        root.addView(save);

        ScrollView scroll = new ScrollView(this);
        scroll.setBackgroundColor(Color.BLACK);
        scroll.addView(root);
        setContentView(scroll);
        getWindow().setStatusBarColor(Color.BLACK);
        getWindow().setNavigationBarColor(Color.BLACK);
    }

    @Override protected void onActivityResult(int request, int code, Intent data) {
        super.onActivityResult(request, code, data);
        if (code != RESULT_OK || data == null || data.getData() == null) return;
        if (request == PICK_ISO) scan(data.getData());
        else if (request == SAVE_XEX) export(data.getData());
    }

    private void scan(Uri iso) {
        setBusy(true, "Reading the disc image…");
        result = null;
        save.setVisibility(View.GONE);
        details.setText("");
        worker.execute(() -> {
            File out = new File(getCacheDir(), "default.xex");
            try (ParcelFileDescriptor pfd = getContentResolver().openFileDescriptor(iso, "r");
                 FileInputStream in = new FileInputStream(pfd.getFileDescriptor());
                 FileChannel channel = in.getChannel()) {
                DiscScanner.Result r = DiscScanner.scan(channel, out);
                main.post(() -> show(r));
            } catch (Exception e) {
                main.post(() -> { setBusy(false, "Couldn't read that file: " + e.getMessage()); });
            }
        });
    }

    private void show(DiscScanner.Result r) {
        result = r;
        String headline;
        if (r.known == null) headline = "Game not in the list yet (title " + r.info.titleId + "). You can still save its default.xex.";
        else headline = r.known.game + " (" + r.known.region + ") found.\n" + r.known.note;
        setBusy(false, headline);
        details.setText("Title ID     " + r.info.titleId
            + "\nMedia ID     " + r.info.mediaId
            + "\nVersion      " + r.info.version
            + "\nDisc         " + r.info.discNumber + " of " + r.info.discCount
            + "\nFiles        " + r.discFiles
            + "\nXEX size     " + r.xexSize + " bytes"
            + "\nXEX SHA-256  " + r.sha256);
        save.setVisibility(View.VISIBLE);
    }

    private void export(Uri dest) {
        if (result == null) return;
        setBusy(true, "Saving…");
        DiscScanner.Result r = result;
        worker.execute(() -> {
            try (InputStream in = Files.newInputStream(r.xex.toPath());
                 OutputStream out = getContentResolver().openOutputStream(dest)) {
                byte[] buffer = new byte[1 << 20];
                int n;
                while ((n = in.read(buffer)) > 0) out.write(buffer, 0, n);
                main.post(() -> setBusy(false, "Saved. Send this file to Claude in the Claude app to start the game profile."));
            } catch (Exception e) {
                main.post(() -> setBusy(false, "Couldn't save: " + e.getMessage()));
            }
        });
    }

    private String suggestedName() {
        String game = result.known != null ? result.known.game.replace(' ', '_') : result.info.titleId;
        return game + "_" + result.sha256.substring(0, 8) + "_default.xex";
    }

    private void setBusy(boolean on, String message) {
        busy.setVisibility(on ? View.VISIBLE : View.GONE);
        pick.setEnabled(!on);
        save.setEnabled(!on);
        status.setText(message);
    }

    private TextView text(String s, int sp, int color) {
        TextView t = new TextView(this);
        t.setText(s);
        t.setTextSize(sp);
        t.setTextColor(color);
        t.setPadding(0, dp(8), 0, dp(8));
        return t;
    }

    private Button button(String s) {
        Button b = new Button(this);
        b.setText(s);
        b.setAllCaps(false);
        b.setTextSize(18);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        lp.topMargin = dp(16);
        b.setLayoutParams(lp);
        b.setGravity(Gravity.CENTER);
        return b;
    }

    private int dp(int v) { return Math.round(v * getResources().getDisplayMetrics().density); }

    @Override protected void onDestroy() { worker.shutdownNow(); super.onDestroy(); }
}
