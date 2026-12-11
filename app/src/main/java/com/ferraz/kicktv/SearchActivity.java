package com.ferraz.kicktv;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Intent;
import android.graphics.Color;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.text.InputType;
import android.view.KeyEvent;
import android.view.inputmethod.EditorInfo;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/** Busca canais pelo nome; OK num resultado abre Assistir / Favoritar. */
public class SearchActivity extends Activity {

    private final ExecutorService io = Executors.newSingleThreadExecutor();
    private final Handler ui = new Handler(Looper.getMainLooper());

    private Prefs prefs;
    private EditText input;
    private TextView info;
    private LinearLayout results;
    private int searchToken;

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        prefs = new Prefs(this);

        LinearLayout root = Ui.screen(this);
        root.addView(Ui.title(this, "Buscar canal"));

        LinearLayout bar = new LinearLayout(this);
        bar.setOrientation(LinearLayout.HORIZONTAL);
        bar.setPadding(0, Ui.dp(this, 12), 0, Ui.dp(this, 12));

        input = new EditText(this);
        input.setHint("nome do streamer");
        input.setHintTextColor(Color.GRAY);
        input.setTextColor(Color.WHITE);
        input.setTextSize(20);
        input.setSingleLine(true);
        input.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS);
        input.setImeOptions(EditorInfo.IME_ACTION_SEARCH);
        input.setBackground(Ui.cardBackground(this));
        input.setPadding(Ui.dp(this, 16), Ui.dp(this, 10), Ui.dp(this, 16), Ui.dp(this, 10));
        input.setOnEditorActionListener((v, actionId, ev) -> {
            boolean enter = ev != null && ev.getKeyCode() == KeyEvent.KEYCODE_ENTER
                    && ev.getAction() == KeyEvent.ACTION_DOWN;
            if (actionId == EditorInfo.IME_ACTION_SEARCH || actionId == EditorInfo.IME_ACTION_DONE || enter) {
                runSearch();
                return true;
            }
            return false;
        });
        bar.addView(input, new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));

        Button go = Ui.button(this, "Buscar", 18);
        go.setOnClickListener(v -> runSearch());
        bar.addView(go, Ui.barParams(this, true));
        root.addView(bar);

        info = Ui.hint(this, "Digite o nome e confirme no teclado.  ★ = já está nos favoritos");
        root.addView(info);

        ScrollView scroll = new ScrollView(this);
        results = new LinearLayout(this);
        results.setOrientation(LinearLayout.VERTICAL);
        results.setPadding(0, Ui.dp(this, 8), 0, 0);
        scroll.addView(results);
        root.addView(scroll, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f));

        setContentView(root);
        input.requestFocus();
    }

    @Override
    protected void onDestroy() {
        ui.removeCallbacksAndMessages(null);
        io.shutdownNow();
        super.onDestroy();
    }

    private void runSearch() {
        final String q = input.getText().toString().trim();
        if (q.isEmpty()) return;
        final int token = ++searchToken;
        info.setText("Buscando \"" + q + "\"...");
        results.removeAllViews();
        io.execute(() -> {
            List<KickApi.Channel> found = null;
            String err = null;
            try {
                found = KickApi.search(q);
            } catch (Exception e) {
                err = e.getMessage();
            }
            final List<KickApi.Channel> res = found;
            final String error = err;
            ui.post(() -> {
                if (token != searchToken || isFinishing()) return;
                if (res == null) {
                    info.setText("Erro na busca: " + error);
                } else if (res.isEmpty()) {
                    info.setText("Nada encontrado para \"" + q + "\".");
                } else {
                    showResults(q, res);
                }
            });
        });
    }

    private void showResults(String q, List<KickApi.Channel> found) {
        // ao vivo primeiro, depois por seguidores
        List<KickApi.Channel> sorted = new ArrayList<>(found);
        java.util.Collections.sort(sorted, (a, b) -> {
            if (a.live != b.live) return a.live ? -1 : 1;
            return b.followers - a.followers;
        });
        info.setText(sorted.size() + " canais para \"" + q + "\"  •  OK para assistir ou favoritar  •  ★ = favorito");
        results.removeAllViews();
        for (final KickApi.Channel ch : sorted) {
            final Button b = Ui.button(this, "", 20);
            label(b, ch);
            b.setOnClickListener(v -> askAction(ch, b));
            results.addView(b, Ui.rowParams(this));
        }
        results.getChildAt(0).requestFocus();
    }

    private void label(Button b, KickApi.Channel ch) {
        String star = prefs.isFavorite(ch.slug) ? "★ " : "";
        String state = ch.live ? "●  AO VIVO" : "offline";
        b.setText(star + ch.name + "   ·   " + state + "   ·   " + Ui.compact(ch.followers) + " seguidores");
        b.setTextColor(ch.live ? Color.WHITE : Color.LTGRAY);
    }

    private void askAction(final KickApi.Channel ch, final Button b) {
        final boolean fav = prefs.isFavorite(ch.slug);
        final List<String> labels = new ArrayList<>();
        if (ch.live) labels.add("Assistir agora");
        labels.add(fav ? "Remover dos favoritos" : "Adicionar aos favoritos");
        new AlertDialog.Builder(this)
                .setTitle(ch.name)
                .setItems(labels.toArray(new String[0]), (d, which) -> {
                    String pick = labels.get(which);
                    if (pick.startsWith("Assistir")) {
                        startActivity(new Intent(this, PlayerActivity.class)
                                .putExtra(PlayerActivity.EXTRA_SLUG, ch.slug));
                    } else {
                        boolean now = prefs.toggleFavorite(ch.slug);
                        Toast.makeText(this, ch.name + (now ? " adicionado aos favoritos" : " removido dos favoritos"),
                                Toast.LENGTH_SHORT).show();
                        label(b, ch);
                    }
                })
                .show();
    }
}
