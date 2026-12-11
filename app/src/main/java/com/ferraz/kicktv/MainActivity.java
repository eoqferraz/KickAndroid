package com.ferraz.kicktv;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Intent;
import android.graphics.Color;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/** Tela inicial: favoritos com status ao vivo, busca e qualidade. */
public class MainActivity extends Activity {

    private final ExecutorService io = Executors.newFixedThreadPool(3);
    private final Handler ui = new Handler(Looper.getMainLooper());
    private final Map<String, KickApi.Channel> status = new HashMap<>();

    private Prefs prefs;
    private LinearLayout list;
    private Button qualityBtn;

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        prefs = new Prefs(this);

        LinearLayout root = Ui.screen(this);
        root.addView(Ui.title(this, "Kick TV"));

        LinearLayout bar = new LinearLayout(this);
        bar.setOrientation(LinearLayout.HORIZONTAL);
        bar.setPadding(0, Ui.dp(this, 12), 0, Ui.dp(this, 12));
        Button search = Ui.button(this, "Buscar canal", 18);
        search.setOnClickListener(v -> startActivity(new Intent(this, SearchActivity.class)));
        qualityBtn = Ui.button(this, "", 18);
        qualityBtn.setOnClickListener(v -> askQuality());
        Button refresh = Ui.button(this, "Atualizar", 18);
        refresh.setOnClickListener(v -> refreshAll());
        bar.addView(search, Ui.barParams(this, false));
        bar.addView(qualityBtn, Ui.barParams(this, true));
        bar.addView(refresh, Ui.barParams(this, true));
        root.addView(bar);

        root.addView(Ui.hint(this, "Favoritos  •  OK abre a live  •  segure OK para mover ou remover"));

        ScrollView scroll = new ScrollView(this);
        list = new LinearLayout(this);
        list.setOrientation(LinearLayout.VERTICAL);
        list.setPadding(0, Ui.dp(this, 8), 0, 0);
        scroll.addView(list);
        root.addView(scroll, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f));

        setContentView(root);
        updateQualityLabel();
    }

    @Override
    protected void onResume() {
        super.onResume();
        updateQualityLabel(); // pode ter mudado no player
        rebuildList(null);
        refreshAll();
    }

    @Override
    protected void onDestroy() {
        ui.removeCallbacksAndMessages(null);
        io.shutdownNow();
        super.onDestroy();
    }

    private void rebuildList(String focusSlug) {
        list.removeAllViews();
        List<String> favs = prefs.favorites();
        if (favs.isEmpty()) {
            TextView t = Ui.hint(this, "Nenhum favorito ainda. Use \"Buscar canal\" e adicione.");
            t.setTextSize(18);
            list.addView(t);
            return;
        }
        Button toFocus = null;
        for (final String slug : favs) {
            Button b = Ui.button(this, "", 20);
            b.setTag(slug);
            paint(b, slug);
            b.setOnClickListener(v -> openChannel(slug));
            b.setOnLongClickListener(v -> { askEdit(slug); return true; });
            list.addView(b, Ui.rowParams(this));
            if (slug.equals(focusSlug)) toFocus = b;
        }
        if (toFocus != null) toFocus.requestFocus();
        else if (getCurrentFocus() == null) list.getChildAt(0).requestFocus();
    }

    private void paint(Button b, String slug) {
        KickApi.Channel ch = status.get(slug);
        if (ch == null) {
            b.setText(slug + "   ·   carregando...");
            b.setTextColor(Color.LTGRAY);
        } else if (!ch.live) {
            b.setText(ch.name + "   ·   offline");
            b.setTextColor(Color.GRAY);
        } else {
            String t = ch.title.length() > 90 ? ch.title.substring(0, 90) + "…" : ch.title;
            b.setText("●  " + ch.name + "   ·   AO VIVO   ·   " + Ui.number(ch.viewers) + " assistindo\n" + t);
            b.setTextColor(Color.WHITE);
        }
    }

    private void refreshAll() {
        for (final String slug : prefs.favorites()) {
            io.execute(() -> {
                KickApi.Channel ch = null;
                String err = null;
                try {
                    ch = KickApi.fetch(slug);
                } catch (Exception e) {
                    err = e.getMessage();
                }
                final KickApi.Channel res = ch;
                final String error = err;
                ui.post(() -> {
                    if (isFinishing()) return;
                    if (res != null) status.put(slug, res);
                    for (int i = 0; i < list.getChildCount(); i++) {
                        if (slug.equals(list.getChildAt(i).getTag())) {
                            Button b = (Button) list.getChildAt(i);
                            if (res != null) paint(b, slug);
                            else b.setText(slug + "   ·   erro: " + error);
                        }
                    }
                });
            });
        }
    }

    private void openChannel(String slug) {
        KickApi.Channel ch = status.get(slug);
        if (ch != null && !ch.live) {
            Toast.makeText(this, ch.name + " está offline", Toast.LENGTH_SHORT).show();
            return;
        }
        startActivity(new Intent(this, PlayerActivity.class).putExtra(PlayerActivity.EXTRA_SLUG, slug));
    }

    private void askEdit(final String slug) {
        final List<String> favs = prefs.favorites();
        final int i = favs.indexOf(slug);
        String[] options = {"Mover para cima", "Mover para baixo", "Remover dos favoritos"};
        new AlertDialog.Builder(this)
                .setTitle(slug)
                .setItems(options, (d, which) -> {
                    if (which == 0 && i > 0) {
                        favs.remove(i);
                        favs.add(i - 1, slug);
                    } else if (which == 1 && i >= 0 && i < favs.size() - 1) {
                        favs.remove(i);
                        favs.add(i + 1, slug);
                    } else if (which == 2) {
                        favs.remove(slug);
                    }
                    prefs.setFavorites(favs);
                    rebuildList(which == 2 ? null : slug);
                })
                .show();
    }

    private void askQuality() {
        new AlertDialog.Builder(this)
                .setTitle("Qualidade máxima")
                .setSingleChoiceItems(Prefs.QUALITY_LABELS, prefs.quality(), (d, which) -> {
                    prefs.setQuality(which);
                    updateQualityLabel();
                    d.dismiss();
                })
                .show();
    }

    private void updateQualityLabel() {
        qualityBtn.setText("Qualidade: " + Prefs.QUALITY_LABELS[prefs.quality()]);
    }
}
