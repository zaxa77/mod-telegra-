package org.telegram.ui;

import android.content.Context;
import android.content.SharedPreferences;
import android.media.AudioAttributes;
import android.media.AudioManager;
import android.media.MediaPlayer;
import android.net.Uri;

import org.json.JSONArray;
import org.json.JSONObject;
import org.telegram.messenger.ApplicationLoader;
import org.telegram.messenger.FileLog;
import org.telegram.messenger.R;

import java.util.ArrayList;

/** Feathgram: the French playlist. Five tracks come with the app, the rest are the user's own files. UI thread only. */
public class FeathPlayer {

    public static class Track {
        public final String title;
        public final int res;
        public final Uri uri;
        public final boolean calm;

        Track(String title, int res, Uri uri, boolean calm) {
            this.title = title;
            this.res = res;
            this.uri = uri;
            this.calm = calm;
        }
    }

    private static final Track[] BUILT_IN = {
            new Track("Matin sur la Seine", R.raw.feath_music_1, null, true),
            new Track("Pluie \u00e0 Paris", R.raw.feath_music_2, null, true),
            new Track("Valse de Montmartre", R.raw.feath_music_3, null, false),
            new Track("Caf\u00e9 La Plume", R.raw.feath_music_4, null, false),
            new Track("F\u00eate au village", R.raw.feath_music_5, null, false)
    };

    private static MediaPlayer player;
    private static String current;
    private static boolean prepared, playing;
    private static Runnable listener;

    private static final AudioManager.OnAudioFocusChangeListener focus = change -> {
        // a voice message, a video or a call takes over
        if (change == AudioManager.AUDIOFOCUS_LOSS || change == AudioManager.AUDIOFOCUS_LOSS_TRANSIENT) {
            pause();
        }
    };

    private static SharedPreferences prefs() {
        return ApplicationLoader.applicationContext.getSharedPreferences("feathconfig", Context.MODE_PRIVATE);
    }

    private static AudioManager audio() {
        return (AudioManager) ApplicationLoader.applicationContext.getSystemService(Context.AUDIO_SERVICE);
    }

    public static ArrayList<Track> tracks() {
        final ArrayList<Track> list = new ArrayList<>();
        java.util.Collections.addAll(list, BUILT_IN);
        try {
            final JSONArray own = new JSONArray(prefs().getString("playlist", "[]"));
            for (int i = 0; i < own.length(); i++) {
                final JSONObject o = own.getJSONObject(i);
                list.add(new Track(o.getString("title"), 0, Uri.parse(o.getString("uri")), false));
            }
        } catch (Exception e) {
            FileLog.e(e);
        }
        return list;
    }

    public static void add(Uri uri, String title) {
        try {
            final JSONArray own = new JSONArray(prefs().getString("playlist", "[]"));
            own.put(new JSONObject().put("uri", uri.toString()).put("title", title));
            prefs().edit().putString("playlist", own.toString()).apply();
        } catch (Exception e) {
            FileLog.e(e);
        }
    }

    public static void remove(Uri uri) {
        if (isCurrent(uri.toString())) {
            stop();
        }
        try {
            final JSONArray own = new JSONArray(prefs().getString("playlist", "[]"));
            final JSONArray left = new JSONArray();
            for (int i = 0; i < own.length(); i++) {
                if (!own.getJSONObject(i).getString("uri").equals(uri.toString())) {
                    left.put(own.getJSONObject(i));
                }
            }
            prefs().edit().putString("playlist", left.toString()).apply();
        } catch (Exception e) {
            FileLog.e(e);
        }
    }

    private static String key(Track track) {
        return track.uri != null ? track.uri.toString() : "res" + track.res;
    }

    private static boolean isCurrent(String key) {
        return key.equals(current);
    }

    public static boolean isCurrent(Track track) {
        return isCurrent(key(track));
    }

    public static boolean isPlaying() {
        return playing;
    }

    public static void setListener(Runnable r) {
        listener = r;
    }

    private static void changed() {
        if (listener != null) {
            listener.run();
        }
    }

    /** Starts the track, or pauses / resumes it when it is already the current one. */
    public static void toggle(Track track) {
        if (isCurrent(track) && player != null) {
            if (playing) {
                pause();
            } else {
                playing = true;
                if (prepared) {
                    requestFocus();
                    player.start();
                }
                changed();
            }
            return;
        }
        play(track);
    }

    private static void requestFocus() {
        audio().requestAudioFocus(focus, AudioManager.STREAM_MUSIC, AudioManager.AUDIOFOCUS_GAIN);
    }

    private static void play(Track track) {
        release();
        final Context context = ApplicationLoader.applicationContext;
        try {
            final MediaPlayer p = new MediaPlayer();
            player = p;
            current = key(track);
            playing = true;
            p.setAudioAttributes(new AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_MEDIA).setContentType(AudioAttributes.CONTENT_TYPE_MUSIC).build());
            final Uri uri = track.uri != null ? track.uri : Uri.parse("android.resource://" + context.getPackageName() + "/" + track.res);
            p.setDataSource(context, uri);
            p.setOnPreparedListener(mp -> {
                if (player != mp) {
                    return;
                }
                prepared = true;
                if (playing) {
                    requestFocus();
                    mp.start();
                }
            });
            p.setOnCompletionListener(mp -> {
                if (player == mp) {
                    next();
                }
            });
            p.setOnErrorListener((mp, what, extra) -> {
                if (player == mp) {
                    stop();
                }
                return true;
            });
            p.prepareAsync();
        } catch (Exception e) {
            FileLog.e(e);
            release();
        }
        changed();
    }

    public static void next() {
        final ArrayList<Track> list = tracks();
        for (int i = 0; i < list.size(); i++) {
            if (isCurrent(list.get(i))) {
                play(list.get((i + 1) % list.size()));
                return;
            }
        }
        stop();
    }

    public static void pause() {
        if (player == null || !playing) {
            return;
        }
        playing = false;
        if (prepared) {
            player.pause();
        }
        changed();
    }

    private static void release() {
        if (player != null) {
            player.release();
            player = null;
        }
        current = null;
        prepared = false;
        playing = false;
    }

    public static void stop() {
        release();
        audio().abandonAudioFocus(focus);
        changed();
    }
}
