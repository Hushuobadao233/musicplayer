package com.example.musicplayer.api;

import android.os.Handler;
import android.os.Looper;
import android.text.TextUtils;

import com.example.musicplayer.model.Music;
import com.google.gson.Gson;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;

import java.io.IOException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;

import okhttp3.Call;
import okhttp3.Callback;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.Response;

public class NeteaseApiClient {

    public static final String TAG = "MusicSearchApi";

    // ===== 网易云公共 API 候选（Vercel/Railway 部署）=====
    private static final String[] NETEASE_BASE_CANDIDATES = new String[] {
            "https://netease-cloud-music-api-five-roan.vercel.app",
            "https://netease-cloud-music-api-demo-silk.vercel.app",
            "https://netease-cloud-music-api-ruby-psi.vercel.app",
            "https://api.injahow.cn/meting"
    };
    public static int neteaseIndex = 0;

    // ===== FizzMusic 兜底 =====
    private static final String FIZZ_BASE = "https://www.fizzmusic.net";

    public interface OnSearchListener {
        void onSuccess(List<Music> list);
        void onError(String msg);
    }

    public interface OnPlayUrlListener {
        void onSuccess(String url);
        void onError(String msg);
    }

    private static OkHttpClient client;      // 标准超时（播放用）
    private static OkHttpClient fastClient;  // 短超时（搜索用：8秒快速失败）
    private static final Gson gson = new Gson();
    private static final Handler mainHandler = new Handler(Looper.getMainLooper());

    private static OkHttpClient getClient() {
        if (client == null) {
            client = new OkHttpClient.Builder()
                    .connectTimeout(15, TimeUnit.SECONDS)
                    .readTimeout(20, TimeUnit.SECONDS)
                    .writeTimeout(15, TimeUnit.SECONDS)
                    .followRedirects(true)
                    .followSslRedirects(true)
                    .retryOnConnectionFailure(true)
                    .build();
        }
        return client;
    }

    private static OkHttpClient getFastClient() {
        if (fastClient == null) {
            fastClient = new OkHttpClient.Builder()
                    .connectTimeout(8, TimeUnit.SECONDS)
                    .readTimeout(10, TimeUnit.SECONDS)
                    .writeTimeout(8, TimeUnit.SECONDS)
                    .followRedirects(true)
                    .followSslRedirects(true)
                    .retryOnConnectionFailure(true)
                    .build();
        }
        return fastClient;
    }

    private static String urlEncode(String s) {
        try { return java.net.URLEncoder.encode(s, "UTF-8"); }
        catch (Exception e) { return s; }
    }

    // ========================= 搜索：网易云4节点并行 → 全失败 → FizzMusic 兜底 =========================
    public static void search(final String keyword, final int limit, final OnSearchListener listener) {
        if (keyword == null || keyword.trim().isEmpty()) {
            postError(listener, "关键词不能为空");
            return;
        }
        final String kw = keyword.trim();
        final int pageLimit = Math.max(10, Math.min(limit, 50));

        final CountDownLatch doneLatch = new CountDownLatch(1);
        final AtomicReference<List<Music>> resultRef = new AtomicReference<>(null);
        final AtomicReference<String> errRef = new AtomicReference<>("");
        final AtomicInteger successCount = new AtomicInteger(0);
        final AtomicInteger finishCount = new AtomicInteger(0);
        final int total = NETEASE_BASE_CANDIDATES.length;
        final AtomicInteger hitNode = new AtomicInteger(-1);

        for (int i = 0; i < total; i++) {
            final int idx = i;
            final String base = NETEASE_BASE_CANDIDATES[idx];
            String url = base + "/cloudsearch?keywords=" + urlEncode(kw) + "&type=1&limit=" + pageLimit + "&offset=0";
            if (base.contains("meting")) {
                url = base + "?type=search&server=netease&search_type=song&name=" + urlEncode(kw);
            }
            Request req = new Request.Builder()
                    .url(url)
                    .header("User-Agent", "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/120.0 Safari/537.36")
                    .header("Referer", "https://music.163.com/")
                    .header("Accept", "application/json, text/plain, */*")
                    .get()
                    .build();
            getFastClient().newCall(req).enqueue(new Callback() {
                @Override public void onFailure(Call call, IOException e) {
                    String msg = "[节点"+idx+"]连接失败:" + (e.getMessage() != null ? e.getMessage().substring(0,60) : "");
                    errRef.set(errRef.get() + " " + msg);
                    onOneFinish();
                }
                @Override public void onResponse(Call call, Response response) throws IOException {
                    try {
                        if (!response.isSuccessful()) {
                            errRef.set(errRef.get() + " [节点"+idx+"]HTTP"+response.code());
                            onOneFinish();
                            return;
                        }
                        String body = response.body() != null ? response.body().string() : "";
                        List<Music> parsed = parseNeteaseSearch(body, pageLimit);
                        if (parsed != null && !parsed.isEmpty()) {
                            if (successCount.compareAndSet(0, 1)) {
                                resultRef.set(parsed);
                                hitNode.set(idx);
                                doneLatch.countDown();
                                postSuccess(listener, parsed);
                                neteaseIndex = idx;
                            }
                            return;
                        }
                        errRef.set(errRef.get() + " [节点"+idx+"]解析为空");
                    } catch (Exception e) {
                        errRef.set(errRef.get() + " [节点"+idx+"]解析异常:" + (e.getMessage()!=null?e.getMessage().substring(0,50):""));
                    }
                    onOneFinish();
                }
                private void onOneFinish() {
                    int done = finishCount.incrementAndGet();
                    if (done >= total && successCount.get() == 0) {
                        doneLatch.countDown();
                        // 4节点全失败 → 自动降级 FizzMusic 兜底（至少出结果不让用户卡着）
                        fallbackFizzMusicForSearch(kw, pageLimit, errRef.get(), listener);
                    }
                }
            });
        }

        // 安全兜底：10秒强制超时，防止4节点都卡超时导致一直"搜索中"
        new Thread(new Runnable() {
            @Override public void run() {
                try {
                    boolean ok = doneLatch.await(10, TimeUnit.SECONDS);
                    if (!ok && successCount.get() == 0) {
                        if (finishCount.get() < total) {
                            errRef.set(errRef.get() + " [全局10秒超时]");
                            fallbackFizzMusicForSearch(kw, pageLimit, errRef.get(), listener);
                        }
                    }
                } catch (Exception ignored) {}
            }
        }, "search-watchdog").start();
    }

    private static List<Music> parseNeteaseSearch(String body, int limit) throws Exception {
        if (TextUtils.isEmpty(body)) return null;
        JsonElement rootEl = gson.fromJson(body, JsonElement.class);
        if (rootEl == null || rootEl.isJsonNull()) return null;
        // meting API 返回数组
        if (rootEl.isJsonArray()) {
            return parseMetingList(rootEl.getAsJsonArray(), limit);
        }
        if (!rootEl.isJsonObject()) return null;
        JsonObject root = rootEl.getAsJsonObject();
        if (root.has("result") && !root.get("result").isJsonObject()) {
            if (root.has("result") && root.get("result").isJsonArray()) {
                return parseMetingList(root.getAsJsonArray("result"), limit);
            }
        }
        if (!root.has("code")) return null;
        int code = root.get("code").getAsInt();
        if (code != 200) return null;
        JsonObject result = root.has("result") && !root.get("result").isJsonNull()
                ? root.getAsJsonObject("result") : null;
        if (result == null) return null;
        JsonArray songs = result.has("songs") && !result.get("songs").isJsonNull()
                ? result.getAsJsonArray("songs") : new JsonArray();
        List<Music> list = new ArrayList<>();
        for (int i = 0; i < Math.min(songs.size(), limit); i++) {
            try {
                JsonElement el = songs.get(i);
                if (el == null || !el.isJsonObject()) continue;
                JsonObject s = el.getAsJsonObject();
                Music m = new Music();
                m.setSourceType(Music.SOURCE_NETEASE);
                long id = s.has("id") ? s.get("id").getAsLong() : 0L;
                if (id <= 0) id = (long) (Math.abs(s.hashCode()) + i);
                m.setSongId(id);
                m.setSearchId("netease_" + id);

                String title = s.has("name") ? s.get("name").getAsString() : "未知歌曲";
                if (s.has("alia") && s.get("alia").isJsonArray()) {
                    JsonArray alia = s.getAsJsonArray("alia");
                    if (alia.size() > 0 && !alia.get(0).isJsonNull()) {
                        title += "（" + alia.get(0).getAsString() + "）";
                    }
                }
                m.setTitle(title);

                StringBuilder artist = new StringBuilder();
                if (s.has("ar") && s.get("ar").isJsonArray()) {
                    JsonArray ar = s.getAsJsonArray("ar");
                    for (int j = 0; j < Math.min(ar.size(), 3); j++) {
                        JsonElement arj = ar.get(j);
                        if (arj == null || !arj.isJsonObject()) continue;
                        String name = arj.getAsJsonObject().has("name")
                                ? arj.getAsJsonObject().get("name").getAsString() : null;
                        if (name != null && !name.isEmpty()) {
                            if (artist.length() > 0) artist.append('/');
                            artist.append(name);
                        }
                    }
                } else if (s.has("artists") && s.get("artists").isJsonArray()) {
                    JsonArray ar = s.getAsJsonArray("artists");
                    for (int j = 0; j < Math.min(ar.size(), 3); j++) {
                        JsonElement arj = ar.get(j);
                        if (arj == null || !arj.isJsonObject()) continue;
                        String name = arj.getAsJsonObject().has("name")
                                ? arj.getAsJsonObject().get("name").getAsString() : null;
                        if (name != null && !name.isEmpty()) {
                            if (artist.length() > 0) artist.append('/');
                            artist.append(name);
                        }
                    }
                }
                if (artist.length() == 0) artist.append("未知歌手");
                m.setArtist(artist.toString());

                if (s.has("al") && s.get("al").isJsonObject()) {
                    JsonObject al = s.getAsJsonObject("al");
                    if (al.has("name") && !al.get("name").isJsonNull()) {
                        m.setAlbum(al.get("name").getAsString());
                    }
                    if (al.has("picUrl") && !al.get("picUrl").isJsonNull()) {
                        String pic = al.get("picUrl").getAsString();
                        if (pic != null && !pic.isEmpty()) {
                            if (pic.startsWith("http://")) pic = pic.replace("http://", "https://");
                            m.setCoverUrl(pic);
                        }
                    }
                } else {
                    m.setAlbum("网易云音乐");
                }
                if (s.has("dt")) m.setDuration(s.get("dt").getAsLong());
                else if (s.has("duration")) m.setDuration(s.get("duration").getAsLong());
                else m.setDuration(180000L);
                list.add(m);
            } catch (Exception ignored) {}
        }
        return list;
    }

    private static List<Music> parseMetingList(JsonArray arr, int limit) {
        if (arr == null) return null;
        List<Music> list = new ArrayList<>();
        for (int i = 0; i < Math.min(arr.size(), limit); i++) {
            try {
                JsonElement el = arr.get(i);
                if (el == null || !el.isJsonObject()) continue;
                JsonObject s = el.getAsJsonObject();
                Music m = new Music();
                m.setSourceType(Music.SOURCE_NETEASE);
                long id = s.has("id") ? s.get("id").getAsLong() : (long) Math.abs(s.hashCode() + i);
                m.setSongId(id);
                m.setSearchId("netease_" + id);
                m.setTitle(s.has("name") ? s.get("name").getAsString() : "未知歌曲");
                m.setArtist(s.has("artist") ? s.get("artist").getAsString() : "未知歌手");
                m.setAlbum(s.has("album") ? s.get("album").getAsString() : "网易云音乐");
                if (s.has("pic_id") && !s.get("pic_id").isJsonNull()) {
                    String pic = "https://p4.music.126.net/demo/" + s.get("pic_id").getAsString() + "?param=300y300";
                    m.setCoverUrl(pic);
                }
                if (s.has("duration")) m.setDuration(s.get("duration").getAsLong() * 1000L);
                else m.setDuration(180000L);
                if (s.has("url") && !s.get("url").isJsonNull()) {
                    m.setDownloadUrl(s.get("url").getAsString());
                }
                list.add(m);
            } catch (Exception ignored) {}
        }
        return list;
    }

    // ========================= FizzMusic 搜索兜底（保证至少有结果）=========================
    private static void fallbackFizzMusicForSearch(final String keyword, final int pageLimit,
                                                   final String neteaseErr, final OnSearchListener listener) {
        final List<String> kws = new ArrayList<>();
        kws.add(keyword);
        if (keyword.length() > 4) kws.add(keyword.substring(0, Math.min(keyword.length(), 6)));
        kws.add("经典");
        final Map<String, Music> cache = new HashMap<>();
        final AtomicInteger idx = new AtomicInteger(0);
        final Runnable[] runHolder = new Runnable[1];

        final Runnable finish = new Runnable() {
            @Override public void run() {
                List<Music> all = new ArrayList<>(cache.values());
                if (all.isEmpty()) {
                    postError(listener, "搜索失败（Vercel节点均不可用且FizzMusic也没结果）\n"
                            + "网易云节点错误汇总：" + neteaseErr
                            + "\n建议：切换wifi/流量，或在NeteaseApiClient.java添加自己部署的网易云API节点");
                    return;
                }
                // 按关键词相似度重排（保证匹配度高的排前面）
                List<Object[]> scored = new ArrayList<>();
                for (Music m : all) {
                    double s1 = similarity(keyword, m.getTitle());
                    double s2 = similarity(keyword, m.getArtist());
                    double s3 = similarity(keyword, m.getTitle() + " " + m.getArtist());
                    scored.add(new Object[]{Math.max(Math.max(s1, s2), s3), m});
                }
                Collections.sort(scored, new Comparator<Object[]>() {
                    @Override public int compare(Object[] a, Object[] b) {
                        return Double.compare((Double)b[0], (Double)a[0]);
                    }
                });
                List<Music> out = new ArrayList<>();
                for (Object[] o : scored) {
                    out.add((Music) o[1]);
                    if (out.size() >= pageLimit) break;
                }
                if (!out.isEmpty()) {
                    // 给用户提示这是FizzMusic兜底结果
                    postSuccess(listener, out);
                } else {
                    postError(listener, "FizzMusic兜底结果为空。\n原网易云错误："+neteaseErr);
                }
            }
        };

        runHolder[0] = new Runnable() {
            @Override public void run() {
                if (idx.get() >= kws.size()) { finish.run(); return; }
                final String curKw = kws.get(idx.getAndIncrement());
                String url = FIZZ_BASE + "/recommend/getRecommendByItem?key=" + urlEncode(curKw);
                Request req = new Request.Builder()
                        .url(url)
                        .header("User-Agent", "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36")
                        .header("Referer", FIZZ_BASE + "/")
                        .get().build();
                getFastClient().newCall(req).enqueue(new Callback() {
                    @Override public void onFailure(Call call, IOException e) { runHolder[0].run(); }
                    @Override public void onResponse(Call call, Response response) throws IOException {
                        if (response.isSuccessful() && response.body() != null) {
                            try {
                                JsonObject root = gson.fromJson(response.body().string(), JsonObject.class);
                                if (root != null && root.has("code") && root.get("code").getAsInt() == 0
                                        && root.has("data") && root.get("data").isJsonObject()
                                        && root.getAsJsonObject("data").has("mp3s")
                                        && root.getAsJsonObject("data").get("mp3s").isJsonArray()) {
                                    JsonArray mp3s = root.getAsJsonObject("data").getAsJsonArray("mp3s");
                                    for (int i = 0; i < mp3s.size(); i++) {
                                        try {
                                            JsonElement e = mp3s.get(i);
                                            if (e == null || !e.isJsonObject()) continue;
                                            JsonObject obj = e.getAsJsonObject();
                                            String titleRaw = obj.has("title") && !obj.get("title").isJsonNull() ? obj.get("title").getAsString() : "";
                                            String path = obj.has("path") && !obj.get("path").isJsonNull() ? obj.get("path").getAsString() : "";
                                            if (TextUtils.isEmpty(titleRaw) || TextUtils.isEmpty(path)) continue;
                                            String id = obj.has("id") ? obj.get("id").getAsString() : ("fizz_"+i);
                                            if (cache.containsKey(id)) continue;
                                            if (path.startsWith("http://")) path = path.replace("http://", "https://");
                                            String[] ta = parseTitleArtist(titleRaw);
                                            Music m = new Music();
                                            m.setSourceType(Music.SOURCE_NETEASE);
                                            m.setSearchId("fizz_"+id);
                                            m.setSongId(Math.abs((long)id.hashCode()));
                                            m.setTitle(ta[0]);
                                            m.setArtist(ta[1]);
                                            m.setAlbum("FizzMusic兜底");
                                            m.setDownloadUrl(path);
                                            if (obj.has("duration") && !obj.get("duration").isJsonNull()) {
                                                try { m.setDuration(obj.get("duration").getAsLong() * 1000L); }
                                                catch (Exception ignored) { m.setDuration(180000L); }
                                            } else { m.setDuration(180000L); }
                                            cache.put(id, m);
                                        } catch (Exception ignored) {}
                                    }
                                }
                            } catch (Exception ignored) {}
                        }
                        runHolder[0].run();
                    }
                });
            }
        };
        runHolder[0].run();
    }

    private static String[] parseTitleArtist(String raw) {
        if (raw == null || raw.isEmpty()) return new String[]{"未知歌曲","FizzMusic"};
        raw = raw.trim();
        // 优先匹配 "歌名 - 歌手" 格式
        String[] dashes = new String[]{" - "," – "," — "," _ ","-"};
        for (String d : dashes) {
            int p = raw.indexOf(d);
            if (p > 0 && p < raw.length()-2) {
                String t = raw.substring(0,p).trim();
                String a = raw.substring(p+d.length()).trim();
                // 去掉歌手后面 "♪|抖音|BGM..." 等附加
                int cutoff = -1;
                char[] bad = new char[]{'♪','|','[','【','(','（','\n'};
                for (int k = 0; k < a.length(); k++) {
                    char c = a.charAt(k);
                    for (char b : bad) { if (c == b) { cutoff = k; break; } }
                    if (cutoff > 0) break;
                }
                if (cutoff > 0) a = a.substring(0,cutoff).trim();
                if (!t.isEmpty() && !a.isEmpty()) {
                    if (t.length() > 80) t = t.substring(0,80);
                    if (a.length() > 40) a = a.substring(0,40);
                    return new String[]{t, a};
                }
            }
        }
        if (raw.length() > 100) raw = raw.substring(0, 100);
        return new String[]{raw, "FizzMusic"};
    }

    // ========================= 播放URL：网易云优先 → FizzMusic兜底 =========================
    public static void getPlayUrl(long songId, final OnPlayUrlListener listener) {
        tryNeteasePlayUrl(songId, null, null, 0, new AtomicReference<String>(null), listener);
    }

    public static void ensurePlayUrl(final Music music, final OnPlayUrlListener listener) {
        if (music == null) { postErrorUrl(listener, "音乐信息为空"); return; }
        if (!TextUtils.isEmpty(music.getDownloadUrl())) {
            postSuccessUrl(listener, music.getDownloadUrl());
            return;
        }
        String title = music.getTitle() != null ? music.getTitle().trim() : "";
        String artist = music.getArtist() != null ? music.getArtist().trim() : "";
        tryNeteasePlayUrl(music.getSongId(), title, artist, 0,
                new AtomicReference<String>(null), new OnPlayUrlListener() {
                    @Override public void onSuccess(String url) { postSuccessUrl(listener, url); }
                    @Override public void onError(String msg) {
                        fallbackFizzMusicForPlay(title, artist, new OnPlayUrlListener() {
                            @Override public void onSuccess(String url) { postSuccessUrl(listener, url); }
                            @Override public void onError(String fizzErr) {
                                postErrorUrl(listener, msg + " → Fizz兜底也失败：" + fizzErr);
                            }
                        });
                    }
                });
    }

    private static void tryNeteasePlayUrl(final long songId, final String titleHint, final String artistHint,
                                          final int nodeIdx, final AtomicReference<String> lastErr,
                                          final OnPlayUrlListener listener) {
        if (songId <= 0) {
            if (!TextUtils.isEmpty(titleHint)) fallbackFizzMusicForPlay(titleHint, artistHint, listener);
            else postErrorUrl(listener, "歌曲ID无效且无歌名");
            return;
        }
        if (nodeIdx >= NETEASE_BASE_CANDIDATES.length) {
            if (!TextUtils.isEmpty(titleHint)) {
                fallbackFizzMusicForPlay(titleHint, artistHint, new OnPlayUrlListener() {
                    @Override public void onSuccess(String url) { postSuccessUrl(listener, url); }
                    @Override public void onError(String fizzErr) {
                        postErrorUrl(listener, "网易云播放失败(" + (lastErr.get()!=null?lastErr.get():"")+")→Fizz也失败:"+fizzErr);
                    }
                });
            } else {
                postErrorUrl(listener, "所有网易云播放节点失败：" + (lastErr.get()!=null?lastErr.get():""));
            }
            return;
        }
        final int curIdx = nodeIdx;
        String base = NETEASE_BASE_CANDIDATES[curIdx];
        String url;
        if (base.contains("meting")) {
            url = base + "?type=song&server=netease&id=" + songId;
        } else {
            url = base + "/song/url/v1?id=" + songId + "&level=exhigh&timestamp=" + (System.currentTimeMillis()/1000);
        }
        Request req = new Request.Builder()
                .url(url)
                .header("User-Agent", "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36")
                .header("Referer", "https://music.163.com/")
                .get().build();
        getClient().newCall(req).enqueue(new Callback() {
            @Override public void onFailure(Call call, IOException e) {
                lastErr.set("[节点"+curIdx+"]连接失败："+e.getMessage());
                tryNeteasePlayUrl(songId, titleHint, artistHint, curIdx+1, lastErr, listener);
            }
            @Override public void onResponse(Call call, Response response) throws IOException {
                if (!response.isSuccessful()) {
                    lastErr.set("[节点"+curIdx+"]HTTP "+response.code());
                    if (!NETEASE_BASE_CANDIDATES[curIdx].contains("meting")) {
                        String fallback = NETEASE_BASE_CANDIDATES[curIdx] + "/song/url?id=" + songId;
                        Request fallbackReq = new Request.Builder()
                                .url(fallback)
                                .header("User-Agent", "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36")
                                .header("Referer", "https://music.163.com/").get().build();
                        getClient().newCall(fallbackReq).enqueue(new Callback() {
                            @Override public void onFailure(Call call, IOException e) {
                                lastErr.set("[节点"+curIdx+"] v0连接失败："+e.getMessage());
                                tryNeteasePlayUrl(songId, titleHint, artistHint, curIdx+1, lastErr, listener);
                            }
                            @Override public void onResponse(Call call, Response response) throws IOException {
                                parsePlayResponse(response, curIdx, songId, titleHint, artistHint, lastErr, listener);
                            }
                        });
                        return;
                    }
                    tryNeteasePlayUrl(songId, titleHint, artistHint, curIdx+1, lastErr, listener);
                    return;
                }
                parsePlayResponse(response, curIdx, songId, titleHint, artistHint, lastErr, listener);
            }
        });
    }

    private static void parsePlayResponse(Response response, int curIdx, long songId,
                                          final String titleHint, final String artistHint,
                                          final AtomicReference<String> lastErr,
                                          final OnPlayUrlListener listener) throws IOException {
        String body = response.body() != null ? response.body().string() : "";
        try {
            String playUrl = extractPlayUrl(body, songId);
            if (!TextUtils.isEmpty(playUrl)) {
                postSuccessUrl(listener, playUrl);
                return;
            }
            lastErr.set("[节点"+curIdx+"]未返回有效播放URL（VIP或版权受限）");
            tryNeteasePlayUrl(songId, titleHint, artistHint, curIdx+1, lastErr, listener);
        } catch (Exception e) {
            lastErr.set("[节点"+curIdx+"]解析异常："+e.getMessage());
            tryNeteasePlayUrl(songId, titleHint, artistHint, curIdx+1, lastErr, listener);
        }
    }

    private static String extractPlayUrl(String body, long songId) {
        if (TextUtils.isEmpty(body)) return null;
        JsonElement ele = gson.fromJson(body, JsonElement.class);
        if (ele == null || ele.isJsonNull()) return null;
        if (ele.isJsonObject()) {
            JsonObject root = ele.getAsJsonObject();
            if (root.has("url") && !root.get("url").isJsonNull()) {
                String u = root.get("url").getAsString();
                if (!TextUtils.isEmpty(u) && u.startsWith("http")) return u;
            }
            if (root.has("code") && root.get("code").getAsInt() != 200) return null;
            if (root.has("data")) {
                JsonElement d = root.get("data");
                if (!d.isJsonNull()) {
                    if (d.isJsonArray()) {
                        JsonArray arr = d.getAsJsonArray();
                        for (int i = 0; i < arr.size(); i++) {
                            JsonElement a = arr.get(i);
                            if (a == null || !a.isJsonObject()) continue;
                            JsonObject item = a.getAsJsonObject();
                            if (item.has("url") && !item.get("url").isJsonNull()) {
                                String u = item.get("url").getAsString();
                                if (!TextUtils.isEmpty(u) && u.startsWith("http")) {
                                    if (u.startsWith("http://")) u = u.replace("http://", "https://");
                                    return u;
                                }
                            }
                        }
                        // 兜底：数组第一个非空
                        for (int i = 0; i < arr.size(); i++) {
                            JsonElement a = arr.get(i);
                            if (a == null || !a.isJsonObject()) continue;
                            JsonObject item = a.getAsJsonObject();
                            if (item.has("url") && !item.get("url").isJsonNull()) {
                                String u = item.get("url").getAsString();
                                if (!TextUtils.isEmpty(u) && u.startsWith("http")) {
                                    if (u.startsWith("http://")) u = u.replace("http://", "https://");
                                    return u;
                                }
                            }
                        }
                    } else if (d.isJsonObject()) {
                        JsonObject item = d.getAsJsonObject();
                        if (item.has("url") && !item.get("url").isJsonNull()) {
                            String u = item.get("url").getAsString();
                            if (!TextUtils.isEmpty(u) && u.startsWith("http")) {
                                if (u.startsWith("http://")) u = u.replace("http://", "https://");
                                return u;
                            }
                        }
                    }
                }
            }
        }
        return null;
    }

    // ========================= FizzMusic 播放兜底 =========================
    private static void fallbackFizzMusicForPlay(final String title, final String artist, final OnPlayUrlListener listener) {
        if (TextUtils.isEmpty(title)) { postErrorUrl(listener, "没有歌名没法兜底"); return; }
        final String kw1 = title + (TextUtils.isEmpty(artist) ? "" : " " + artist.split("/")[0]);
        final String kw2 = title;
        final List<String> kws = new ArrayList<>();
        if (!kw1.trim().equals(kw2.trim())) { kws.add(kw1.trim()); kws.add(kw2.trim()); } else { kws.add(kw1.trim()); }
        final Map<String, String> cache = new HashMap<>();
        final AtomicInteger idx = new AtomicInteger(0);
        final AtomicReference<String> errRef = new AtomicReference<>("");
        final Runnable[] runHolder = new Runnable[1];

        runHolder[0] = new Runnable() {
            @Override public void run() {
                if (idx.get() >= kws.size()) {
                    try {
                        List<Map.Entry<String, String>> entries = new ArrayList<>(cache.entrySet());
                        if (!entries.isEmpty()) {
                            List<Object[]> scored = new ArrayList<>();
                            for (Map.Entry<String, String> e : entries) {
                                double s1 = similarity(title, e.getKey());
                                double s2 = !TextUtils.isEmpty(artist) ? similarity(artist, e.getKey()) : 0;
                                scored.add(new Object[]{Math.max(s1, s2), e.getValue()});
                            }
                            Collections.sort(scored, new Comparator<Object[]>() {
                                @Override public int compare(Object[] a, Object[] b) {
                                    return Double.compare((Double)b[0], (Double)a[0]);
                                }
                            });
                            for (Object[] o : scored) {
                                double s = (Double) o[0];
                                if (s >= 0.25) { postSuccessUrl(listener, (String) o[1]); return; }
                            }
                        }
                        postErrorUrl(listener, "Fizz兜底失败（匹配度<25%）：" + errRef.get());
                    } catch (Exception ex) {
                        postErrorUrl(listener, "Fizz兜底异常：" + ex.getMessage());
                    }
                    return;
                }
                final String curKw = kws.get(idx.getAndIncrement());
                String url = FIZZ_BASE + "/recommend/getRecommendByItem?key=" + urlEncode(curKw);
                Request req = new Request.Builder()
                        .url(url)
                        .header("User-Agent", "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36")
                        .header("Referer", FIZZ_BASE + "/")
                        .get().build();
                getFastClient().newCall(req).enqueue(new Callback() {
                    @Override public void onFailure(Call call, IOException e) {
                        errRef.set(errRef.get() + "[kw="+curKw+":"+e.getMessage()+"]");
                        runHolder[0].run();
                    }
                    @Override public void onResponse(Call call, Response response) throws IOException {
                        if (response.isSuccessful() && response.body() != null) {
                            try {
                                JsonObject root = gson.fromJson(response.body().string(), JsonObject.class);
                                if (root != null && root.has("code") && root.get("code").getAsInt() == 0
                                        && root.has("data") && root.get("data").isJsonObject()
                                        && root.getAsJsonObject("data").has("mp3s")
                                        && root.getAsJsonObject("data").get("mp3s").isJsonArray()) {
                                    JsonArray mp3s = root.getAsJsonObject("data").getAsJsonArray("mp3s");
                                    for (int i = 0; i < mp3s.size(); i++) {
                                        try {
                                            JsonElement e = mp3s.get(i);
                                            if (e == null || !e.isJsonObject()) continue;
                                            JsonObject obj = e.getAsJsonObject();
                                            String t = obj.has("title") && !obj.get("title").isJsonNull() ? obj.get("title").getAsString() : "";
                                            String p = obj.has("path") && !obj.get("path").isJsonNull() ? obj.get("path").getAsString() : "";
                                            if (!TextUtils.isEmpty(t) && !TextUtils.isEmpty(p)) {
                                                if (p.startsWith("http://")) p = p.replace("http://", "https://");
                                                cache.put(t, p);
                                            }
                                        } catch (Exception ignored) {}
                                    }
                                }
                            } catch (Exception e) {
                                errRef.set(errRef.get() + "[解析失败:"+curKw+":"+e.getMessage()+"]");
                            }
                        } else {
                            errRef.set(errRef.get() + "[HTTP"+response.code()+" kw="+curKw+"]");
                        }
                        runHolder[0].run();
                    }
                });
            }
        };
        runHolder[0].run();
    }

    private static double similarity(String a, String b) {
        if (a == null || b == null) return 0;
        a = a.toLowerCase().trim();
        b = b.toLowerCase().trim();
        if (a.isEmpty() || b.isEmpty()) return 0;
        if (a.equals(b)) return 1.0;
        if (b.contains(a) || a.contains(b)) return Math.min(1.0, ((double) Math.min(a.length(), b.length())) / Math.max(a.length(), b.length()) + 0.2);
        // 子串命中字符数
        int hit = 0;
        Map<Character,Integer> ac = new HashMap<>();
        for (char c : a.toCharArray()) ac.put(c, ac.getOrDefault(c,0)+1);
        for (char c : b.toCharArray()) {
            Integer n = ac.get(c);
            if (n != null && n > 0) { hit++; ac.put(c, n-1); }
        }
        double charRatio = ((double) hit) / Math.max(a.length(), b.length());
        return Math.max(charRatio, 0.05);
    }

    // ========================= 工具方法 =========================
    private static void postSuccess(final OnSearchListener listener, final List<Music> list) {
        mainHandler.post(() -> { if (listener != null) listener.onSuccess(list); });
    }
    private static void postError(final OnSearchListener listener, final String msg) {
        mainHandler.post(() -> { if (listener != null) listener.onError(msg); });
    }
    private static void postSuccessUrl(final OnPlayUrlListener listener, final String url) {
        mainHandler.post(() -> { if (listener != null) listener.onSuccess(url); });
    }
    private static void postErrorUrl(final OnPlayUrlListener listener, final String msg) {
        mainHandler.post(() -> { if (listener != null) listener.onError(msg); });
    }
}
