package com.ferraz.kicktv;

import android.app.Activity;
import android.app.AlertDialog;
import android.graphics.Color;
import android.net.Uri;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.Gravity;
import android.view.KeyEvent;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.ProgressBar;
import android.widget.TextView;

import androidx.media3.common.MediaItem;
import androidx.media3.common.MimeTypes;
import androidx.media3.common.PlaybackException;
import androidx.media3.common.Player;
import androidx.media3.datasource.DefaultHttpDataSource;
import androidx.media3.exoplayer.ExoPlayer;
import androidx.media3.exoplayer.hls.HlsMediaSource;
import androidx.media3.exoplayer.trackselection.DefaultTrackSelector;
import androidx.media3.ui.PlayerView;

import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * Player em tela cheia.
 * OK = info (ou tentar de novo)  ·  Cima/baixo ou Canal +/- = proximo favorito
 * Menu = qualidade  ·  Voltar = sair.
 */
public class PlayerActivity extends Activity {

    static final String EXTRA_SLUG = "slug";
    private static final long OFFLINE_RETRY_MS = 60_000;

    private final ExecutorService io = Executors.newSingleThreadExecutor();
    private final Handler ui = new Handler(Looper.getMainLooper());

    private Prefs prefs;
    private ExoPlayer player;
    private DefaultTrackSelector selector;
    private PlayerView view;
    private TextView overlay;
    private ProgressBar spinner;
    private String slug;
    private KickApi.Channel current;
    private int loadToken;

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        prefs = new Prefs(this);
        slug = getIntent().getStringExtra(EXTRA_SLUG);
        if (slug == null) slug = "gaules";

        FrameLayout root = new FrameLayout(this);
        root.setBackgroundColor(Color.BLACK);

        view = new PlayerView(this);
        view.setUseController(false);
        view.setKeepScreenOn(true);
        root.addView(view, new FrameLayout.LayoutParams(-1, -1));

        spinner = new ProgressBar(this);
        root.addView(spinner, new FrameLayout.LayoutParams(-2, -2, Gravity.CENTER));

        overlay = new TextView(this);
        overlay.setTextColor(Color.WHITE);
        overlay.setTextSize(20);
        overlay.setBackgroundColor(0xAA000000);
        int p = Ui.dp(this, 16);
        overlay.setPadding(p, p, p, p);
        root.addView(overlay, new FrameLayout.LayoutParams(-1, -2, Gravity.BOTTOM));

        setContentView(root);
        createPlayer();
        load(slug);
    }

    private void createPlayer() {
        selector = new DefaultTrackSelector(this);
        applyQuality();
        player = new ExoPlayer.Builder(this).setTrackSelector(selector).build();
        player.addListener(new Player.Listener() {
            @Override
            public void onPlaybackStateChanged(int s) {
                spinner.setVisibility(s == Player.STATE_BUFFERING ? View.VISIBLE : View.GONE);
                if (s == Player.STATE_ENDED) load(slug); // live acabou ou caiu: confere de novo
            }

            @Override
            public void onPlayerError(PlaybackException e) {
                if (e.errorCode == PlaybackException.ERROR_CODE_BEHIND_LIVE_WINDOW) {
                    player.seekToDefaultPosition();
                    player.prepare();
                    return;
                }
                showOverlay("Erro ao tocar (" + e.getErrorCodeName() + "). Tentando de novo...", 0);
                ui.removeCallbacks(retry);
                ui.postDelayed(retry, 5000);
            }
        });
        view.setPlayer(player);
    }

    private void applyQuality() {
        int[] max = Prefs.QUALITY_SIZES[prefs.quality()];
        selector.setParameters(selector.buildUponParameters().setMaxVideoSize(max[0], max[1]));
    }

    private final Runnable retry = () -> load(slug);

    private void load(final String target) {
        final int token = ++loadToken;
        ui.removeCallbacks(retry);
        slug = target;
        current = null;
        player.stop();
        spinner.setVisibility(View.VISIBLE);
        showOverlay("Abrindo " + target + "...", 0);
        io.execute(() -> {
            try {
                final KickApi.Channel ch = KickApi.fetch(target);
                ui.post(() -> {
                    if (token != loadToken || isFinishing()) return;
                    current = ch;
                    if (!ch.live || ch.playbackUrl == null) {
                        spinner.setVisibility(View.GONE);
                        showOverlay(ch.name + " está offline agora.\nConfiro de novo a cada minuto  •  cima/baixo: outro favorito", 0);
                        ui.postDelayed(retry, OFFLINE_RETRY_MS);
                        return;
                    }
                    play(ch.playbackUrl);
                    showInfo();
                });
            } catch (final Exception e) {
                ui.post(() -> {
                    if (token != loadToken || isFinishing()) return;
                    spinner.setVisibility(View.GONE);
                    showOverlay("Sem conexão com o Kick (" + e.getMessage() + ").\nTentando de novo em 1 minuto. OK = tentar agora.", 0);
                    ui.postDelayed(retry, OFFLINE_RETRY_MS);
                });
            }
        });
    }

    private void play(String url) {
        DefaultHttpDataSource.Factory http = new DefaultHttpDataSource.Factory()
                .setUserAgent(KickApi.USER_AGENT)
                .setAllowCrossProtocolRedirects(true);
        MediaItem item = new MediaItem.Builder()
                .setUri(Uri.parse(url))
                .setMimeType(MimeTypes.APPLICATION_M3U8)
                .build();
        player.setMediaSource(new HlsMediaSource.Factory(http).createMediaSource(item));
        player.setPlayWhenReady(true);
        player.prepare();
    }

    private void showInfo() {
        if (current == null) return;
        String star = prefs.isFavorite(current.slug) ? "★ " : "";
        showOverlay(star + current.name + "  ·  " + Ui.number(current.viewers) + " assistindo\n" + current.title
                + "\nQualidade máx.: " + Prefs.QUALITY_LABELS[prefs.quality()]
                + "   •   ☰ qualidade   •   cima/baixo: outro favorito", 5000);
    }

    private void askQuality() {
        new AlertDialog.Builder(this)
                .setTitle("Qualidade máxima")
                .setSingleChoiceItems(Prefs.QUALITY_LABELS, prefs.quality(), (d, which) -> {
                    prefs.setQuality(which);
                    applyQuality(); // vale na hora, sem reabrir
                    d.dismiss();
                    showInfo();
                })
                .show();
    }

    private void zap(int dir) {
        List<String> favs = prefs.favorites();
        if (favs.isEmpty() || (favs.size() == 1 && favs.contains(slug))) {
            showOverlay("Adicione mais favoritos para trocar de canal", 3000);
            return;
        }
        int i = favs.indexOf(slug);
        int next = i < 0 ? (dir > 0 ? 0 : favs.size() - 1) : (i + dir + favs.size()) % favs.size();
        load(favs.get(next));
    }

    private final Runnable hideOverlay = () -> overlay.setVisibility(View.GONE);

    private void showOverlay(String text, long hideAfterMs) {
        ui.removeCallbacks(hideOverlay);
        overlay.setText(text);
        overlay.setVisibility(View.VISIBLE);
        if (hideAfterMs > 0) ui.postDelayed(hideOverlay, hideAfterMs);
    }

    @Override
    public boolean onKeyDown(int keyCode, KeyEvent event) {
        switch (keyCode) {
            case KeyEvent.KEYCODE_DPAD_UP:
            case KeyEvent.KEYCODE_CHANNEL_UP:
                zap(-1);
                return true;
            case KeyEvent.KEYCODE_DPAD_DOWN:
            case KeyEvent.KEYCODE_CHANNEL_DOWN:
                zap(+1);
                return true;
            case KeyEvent.KEYCODE_DPAD_CENTER:
            case KeyEvent.KEYCODE_ENTER:
                if (player.isPlaying()) showInfo();
                else load(slug);
                return true;
            case KeyEvent.KEYCODE_MENU:
                askQuality();
                return true;
            case KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE:
                player.setPlayWhenReady(!player.getPlayWhenReady());
                return true;
            default:
                return super.onKeyDown(keyCode, event);
        }
    }

    @Override
    protected void onStop() {
        super.onStop();
        finish(); // live pausada em segundo plano so gasta rede; ao reabrir volta ao vivo
    }

    @Override
    protected void onDestroy() {
        ui.removeCallbacksAndMessages(null);
        io.shutdownNow();
        if (player != null) player.release();
        super.onDestroy();
    }
}
