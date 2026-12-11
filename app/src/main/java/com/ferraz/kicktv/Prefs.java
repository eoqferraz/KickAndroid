package com.ferraz.kicktv;

import android.content.Context;
import android.content.SharedPreferences;

import java.util.ArrayList;
import java.util.List;

/** Favoritos e qualidade, guardados no aparelho. */
final class Prefs {

    static final String[] QUALITY_LABELS = {"Auto", "1080p", "720p", "480p", "360p"};
    static final int[][] QUALITY_SIZES = {
            {Integer.MAX_VALUE, Integer.MAX_VALUE}, {1920, 1080}, {1280, 720}, {854, 480}, {640, 360}};
    static final int DEFAULT_QUALITY = 2; // 720p: mais leve no Wi-Fi 2.4 GHz

    private final SharedPreferences sp;

    Prefs(Context ctx) {
        sp = ctx.getSharedPreferences("kicktv", Context.MODE_PRIVATE);
    }

    List<String> favorites() {
        List<String> list = new ArrayList<>();
        for (String s : sp.getString("favorites", "gaules").split(",")) {
            s = s.trim();
            if (!s.isEmpty() && !list.contains(s)) list.add(s);
        }
        return list;
    }

    void setFavorites(List<String> list) {
        StringBuilder b = new StringBuilder();
        for (String s : list) {
            if (b.length() > 0) b.append(',');
            b.append(s);
        }
        sp.edit().putString("favorites", b.toString()).apply();
    }

    boolean isFavorite(String slug) {
        return favorites().contains(slug);
    }

    /** Adiciona ou remove; devolve true se ficou favorito. */
    boolean toggleFavorite(String slug) {
        List<String> favs = favorites();
        boolean now;
        if (favs.remove(slug)) {
            now = false;
        } else {
            favs.add(slug);
            now = true;
        }
        setFavorites(favs);
        return now;
    }

    int quality() {
        int q = sp.getInt("quality", DEFAULT_QUALITY);
        return q >= 0 && q < QUALITY_LABELS.length ? q : DEFAULT_QUALITY;
    }

    void setQuality(int q) {
        sp.edit().putInt("quality", q).apply();
    }
}
