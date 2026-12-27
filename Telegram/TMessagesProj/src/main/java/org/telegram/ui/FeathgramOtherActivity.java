package org.telegram.ui;

import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.database.Cursor;
import android.net.Uri;
import android.provider.OpenableColumns;
import android.view.View;

import org.telegram.messenger.ApplicationLoader;
import org.telegram.messenger.FeathConfig;
import org.telegram.messenger.FileLog;
import org.telegram.messenger.R;
import org.telegram.ui.Components.RecyclerListView;
import org.telegram.ui.Components.UItem;
import org.telegram.ui.Components.UniversalAdapter;
import org.telegram.ui.Components.UniversalFragment;

import java.util.ArrayList;

/** Feathgram "Other": the French playlist. The music goes on while the rest of the app is used. */
public class FeathgramOtherActivity extends UniversalFragment {

    private static final int ID_ADD = 1;
    private static final int ID_STOP = 2;
    private static final int ID_TRACK = 100;
    private static final int PICK_AUDIO = 7303;

    private final ArrayList<FeathPlayer.Track> tracks = new ArrayList<>();
    private final Runnable changed = () -> {
        if (listView != null && listView.adapter != null) {
            listView.adapter.update(true);
        }
    };

    @Override
    protected boolean useSimpleActionBar() {
        return true;
    }

    @Override
    public View createView(Context context) {
        setHasOwnBackground(true);
        fragmentView = super.createView(context);
        listView.setSections();
        listView.setSectionsDrawBackground(true);
        FeathPlayer.setListener(changed);
        return fragmentView;
    }

    @Override
    public void onResume() {
        super.onResume();
        FeathPlayer.setListener(changed);
        changed.run();
    }

    @Override
    public void onFragmentDestroy() {
        FeathPlayer.setListener(null);
        super.onFragmentDestroy();
    }

    @Override
    protected RecyclerListView getListViewForSimpleGlass() {
        return listView;
    }

    @Override
    public boolean isSupportEdgeToEdge() {
        return true;
    }

    @Override
    protected CharSequence getTitle() {
        return FeathConfig.str(R.string.FeathOther);
    }

    @Override
    protected void fillItems(ArrayList<UItem> items, UniversalAdapter adapter) {
        tracks.clear();
        tracks.addAll(FeathPlayer.tracks());
        items.add(UItem.asHeader(FeathConfig.str(R.string.FeathPlaylistFrench)));
        boolean any = false;
        for (int i = 0; i < tracks.size(); i++) {
            final FeathPlayer.Track track = tracks.get(i);
            final boolean current = FeathPlayer.isCurrent(track);
            any |= current;
            final int icon = current && FeathPlayer.isPlaying() ? R.drawable.msg_round_pause_m : R.drawable.msg_round_play_m;
            final String kind = track.uri != null ? "" : FeathConfig.str(track.calm ? R.string.FeathTrackCalm : R.string.FeathTrackLively);
            items.add(UItem.asButton(ID_TRACK + i, icon, track.title, kind));
        }
        items.add(UItem.asShadow(FeathConfig.str(R.string.FeathPlaylistInfo)));
        items.add(UItem.asButton(ID_ADD, R.drawable.msg_add, FeathConfig.str(R.string.FeathPlaylistAdd)));
        if (any) {
            items.add(UItem.asButton(ID_STOP, R.drawable.msg_delete, FeathConfig.str(R.string.FeathPlaylistStop)));
        }
        items.add(UItem.asShadow(null));
    }

    @Override
    protected void onClick(UItem item, View view, int position, float x, float y) {
        if (item.id == ID_ADD) {
            final Intent intent = new Intent(Intent.ACTION_OPEN_DOCUMENT);
            intent.addCategory(Intent.CATEGORY_OPENABLE);
            intent.setType("audio/*");
            try {
                startActivityForResult(intent, PICK_AUDIO);
            } catch (Exception e) {
                FileLog.e(e);
            }
        } else if (item.id == ID_STOP) {
            FeathPlayer.stop();
        } else if (item.id >= ID_TRACK && item.id - ID_TRACK < tracks.size()) {
            FeathPlayer.toggle(tracks.get(item.id - ID_TRACK));
        }
    }

    @Override
    protected boolean onLongClick(UItem item, View view, int position, float x, float y) {
        final int i = item.id - ID_TRACK;
        if (i < 0 || i >= tracks.size() || tracks.get(i).uri == null) {
            return false;
        }
        FeathPlayer.remove(tracks.get(i).uri);
        changed.run();
        return true;
    }

    @Override
    public void onActivityResultFragment(int requestCode, int resultCode, Intent data) {
        if (requestCode != PICK_AUDIO || resultCode != Activity.RESULT_OK || data == null || data.getData() == null) {
            return;
        }
        final Uri uri = data.getData();
        try {
            // keeps the file readable after the app is restarted
            ApplicationLoader.applicationContext.getContentResolver().takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION);
        } catch (Exception e) {
            FileLog.e(e);
        }
        String title = uri.getLastPathSegment();
        try (Cursor cursor = ApplicationLoader.applicationContext.getContentResolver().query(uri, new String[]{OpenableColumns.DISPLAY_NAME}, null, null, null)) {
            if (cursor != null && cursor.moveToFirst() && cursor.getString(0) != null) {
                title = cursor.getString(0).replaceAll("\\.[A-Za-z0-9]{2,5}$", "");
            }
        } catch (Exception e) {
            FileLog.e(e);
        }
        FeathPlayer.add(uri, title == null ? "?" : title);
        changed.run();
    }
}
