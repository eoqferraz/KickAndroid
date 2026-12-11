package com.ferraz.kicktv;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.net.URLEncoder;
import java.util.ArrayList;
import java.util.List;

/** Le canais e busca da API do site do Kick (nao oficial). */
final class KickApi {

    static final String USER_AGENT =
            "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 "
                    + "(KHTML, like Gecko) Chrome/131.0 Safari/537.36";

    static final class Channel {
        String slug;
        String name;
        boolean live;
        int viewers;
        int followers;
        String title = "";
        String playbackUrl;
    }

    static final class NotFound extends IOException {
        NotFound(String slug) { super("Canal '" + slug + "' não existe"); }
    }

    private KickApi() {}

    /** Dados completos de um canal, com o link da live (token novo a cada chamada). */
    static Channel fetch(String slug) throws IOException {
        try {
            JSONObject o = new JSONObject(get("https://kick.com/api/v2/channels/"
                    + URLEncoder.encode(slug, "UTF-8"), slug));
            Channel ch = new Channel();
            ch.slug = o.optString("slug", slug);
            JSONObject user = o.optJSONObject("user");
            ch.name = user != null ? user.optString("username", ch.slug) : ch.slug;
            ch.followers = o.optInt("followers_count", 0);
            String pb = o.optString("playback_url", "");
            ch.playbackUrl = pb.isEmpty() || "null".equals(pb) ? null : pb;
            JSONObject ls = o.optJSONObject("livestream");
            if (ls != null) {
                ch.live = ls.optBoolean("is_live", true);
                ch.viewers = ls.optInt("viewer_count", 0);
                ch.title = ls.optString("session_title", "");
            }
            return ch;
        } catch (JSONException e) {
            throw new IOException("Resposta inesperada do Kick", e);
        }
    }

    /** Busca canais pelo nome. Resultado sem link da live: use fetch() para tocar. */
    static List<Channel> search(String query) throws IOException {
        List<Channel> out = new ArrayList<>();
        try {
            JSONObject o = new JSONObject(get("https://kick.com/api/search?searched_word="
                    + URLEncoder.encode(query, "UTF-8"), query));
            JSONArray arr = o.optJSONArray("channels");
            if (arr == null) return out;
            for (int i = 0; i < arr.length(); i++) {
                JSONObject c = arr.optJSONObject(i);
                if (c == null || c.optBoolean("is_banned", false)) continue;
                Channel ch = new Channel();
                ch.slug = c.optString("slug", "");
                if (ch.slug.isEmpty()) continue;
                JSONObject user = c.optJSONObject("user");
                ch.name = user != null ? user.optString("username", ch.slug) : ch.slug;
                ch.live = c.optBoolean("isLive", c.optBoolean("is_live", false));
                ch.followers = c.optInt("followers_count", c.optInt("followersCount", 0));
                out.add(ch);
            }
            return out;
        } catch (JSONException e) {
            throw new IOException("Resposta inesperada do Kick", e);
        }
    }

    private static String get(String url, String what) throws IOException {
        HttpURLConnection c = (HttpURLConnection) new URL(url).openConnection();
        c.setConnectTimeout(10000);
        c.setReadTimeout(10000);
        c.setRequestProperty("User-Agent", USER_AGENT);
        c.setRequestProperty("Accept", "application/json");
        try {
            int code = c.getResponseCode();
            if (code == 404) throw new NotFound(what);
            if (code != 200) throw new IOException("Kick respondeu HTTP " + code);
            InputStream in = c.getInputStream();
            try {
                ByteArrayOutputStream bytes = new ByteArrayOutputStream();
                byte[] buf = new byte[8192];
                int n;
                while ((n = in.read(buf)) > 0) bytes.write(buf, 0, n);
                return bytes.toString("UTF-8");
            } finally {
                in.close();
            }
        } finally {
            c.disconnect();
        }
    }
}
