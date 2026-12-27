package org.telegram.ui;

import static org.telegram.messenger.AndroidUtilities.dp;

import android.content.Context;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.text.TextUtils;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.ChatObject;
import org.telegram.messenger.FeathCategories;
import org.telegram.messenger.MessageObject;
import org.telegram.messenger.MessagesController;
import org.telegram.messenger.NotificationCenter;
import org.telegram.messenger.UserConfig;
import org.telegram.messenger.UserObject;
import org.telegram.tgnet.TLObject;
import org.telegram.tgnet.TLRPC;
import org.telegram.ui.ActionBar.BaseFragment;
import org.telegram.ui.Components.AvatarDrawable;
import org.telegram.ui.Components.BackupImageView;
import org.telegram.ui.Components.Forum.ForumUtilities;
import org.telegram.ui.Components.LayoutHelper;

import java.util.ArrayList;
import java.util.HashSet;

/**
 * Feathgram: the main screen laid out like a community app. Groups and channels are the
 * "servers" on the left, their topics are the "channels", private chats live under the top button.
 * All data is the real account; chats open in the ordinary chat screen.
 */
public class FeathDiscordView extends FrameLayout implements NotificationCenter.NotificationCenterDelegate {

    private static final int RAIL = 0xFF101216, PANEL = 0xFF191C22, CARD = 0xFF2B303A,
            TEXT = 0xFFE9EBF0, MUTED = 0xFF959BA8, ACCENT = 0xFF2FBF9B, DANGER = 0xFFEF5A5A;

    private static final int TAB_HOME = 0, TAB_NOTIFY = 1, TAB_YOU = 2;

    private final BaseFragment fragment;
    private final int account;

    private final RecyclerView rail, list;
    private final LinearLayout title, tabs;
    private final TextView titleText, titleAction;

    private final ArrayList<Row> railRows = new ArrayList<>();
    private final ArrayList<Row> listRows = new ArrayList<>();
    private final Adapter railAdapter = new Adapter(railRows);
    private final Adapter listAdapter = new Adapter(listRows);
    private final HashSet<String> collapsed = new HashSet<>();

    private int tab = TAB_HOME;
    /** Dialog id of the selected server, 0 for private chats. */
    private long selected;

    private final Runnable refresh = this::refresh;

    private interface Factory {
        View create(Context context);
    }

    private static class Row {
        final Factory factory;

        Row(Factory factory) {
            this.factory = factory;
        }
    }

    public FeathDiscordView(Context context, BaseFragment fragment) {
        super(context);
        this.fragment = fragment;
        this.account = fragment.getCurrentAccount();
        setBackgroundColor(RAIL);
        setClickable(true);
        setPadding(0, AndroidUtilities.statusBarHeight, 0, AndroidUtilities.navigationBarHeight);

        final LinearLayout root = column(context);
        final LinearLayout top = new LinearLayout(context);

        rail = recycler(context, railAdapter);
        top.addView(rail, LayoutHelper.createLinear(68, LayoutHelper.MATCH_PARENT));

        final LinearLayout side = column(context);
        side.setBackground(round(PANEL, 18));
        title = new LinearLayout(context);
        title.setGravity(Gravity.CENTER_VERTICAL);
        title.setPadding(dp(14), dp(10), dp(6), dp(6));
        titleText = label(context, "", 18, TEXT, true);
        title.addView(titleText, LayoutHelper.createLinear(0, LayoutHelper.WRAP_CONTENT, 1f));
        titleAction = label(context, "", 22, TEXT, false);
        titleAction.setGravity(Gravity.CENTER);
        title.addView(titleAction, LayoutHelper.createLinear(40, 40));
        side.addView(title);
        list = recycler(context, listAdapter);
        list.setPadding(dp(6), 0, dp(6), dp(12));
        list.setClipToPadding(false);
        side.addView(list, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, 0, 1f));
        top.addView(side, LayoutHelper.createLinear(0, LayoutHelper.MATCH_PARENT, 1f));

        root.addView(top, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, 0, 1f));
        tabs = new LinearLayout(context);
        root.addView(tabs, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, 56));
        addView(root, LayoutHelper.createFrame(LayoutHelper.MATCH_PARENT, LayoutHelper.MATCH_PARENT));
    }

    // ---------- updates ----------

    private final int[] events = {
            NotificationCenter.dialogsNeedReload,
            NotificationCenter.updateInterfaces,
            NotificationCenter.topicsDidLoaded,
            NotificationCenter.chatInfoDidLoad,
            NotificationCenter.didReceiveNewMessages
    };

    @Override
    protected void onAttachedToWindow() {
        super.onAttachedToWindow();
        for (int event : events) {
            NotificationCenter.getInstance(account).addObserver(this, event);
        }
        refresh();
    }

    @Override
    protected void onDetachedFromWindow() {
        super.onDetachedFromWindow();
        for (int event : events) {
            NotificationCenter.getInstance(account).removeObserver(this, event);
        }
        removeCallbacks(refresh);
    }

    @Override
    public void didReceivedNotification(int id, int account, Object... args) {
        removeCallbacks(refresh);
        postDelayed(refresh, 250);
    }

    public void refresh() {
        buildRail();
        buildList();
        buildTabs();
    }

    private MessagesController controller() {
        return MessagesController.getInstance(account);
    }

    private ArrayList<TLRPC.Dialog> dialogs() {
        final ArrayList<TLRPC.Dialog> result = new ArrayList<>();
        for (TLRPC.Dialog d : new ArrayList<>(controller().getDialogs(0))) {
            if (d instanceof TLRPC.TL_dialogFolder) continue;
            if (d.id > 0 ? controller().getUser(d.id) != null : controller().getChat(-d.id) != null) {
                result.add(d);
            }
        }
        return result;
    }

    private static boolean isPrivate(TLRPC.Dialog d) {
        return d.id > 0;
    }

    // ---------- rail ----------

    private void buildRail() {
        railRows.clear();
        final ArrayList<TLRPC.Dialog> all = dialogs();
        int directUnread = 0;
        for (TLRPC.Dialog d : all) {
            if (isPrivate(d) && !controller().isDialogMuted(d.id, 0)) directUnread += d.unread_count;
        }
        final int unread = directUnread;
        railRows.add(new Row(context -> {
            final TextView icon = label(context, "✉", 20, 0xFFFFFFFF, true);
            icon.setGravity(Gravity.CENTER);
            icon.setBackground(round(ACCENT, selected == 0 ? 16 : 24));
            return railCell(context, icon, selected == 0, unread, v -> select(0));
        }));
        for (TLRPC.Dialog d : all) {
            if (isPrivate(d)) continue;
            final long id = d.id;
            final int count = d.unread_count;
            railRows.add(new Row(context -> {
                final View icon = avatar(context, controller().getChat(-id), selected == id ? 16 : 24);
                return railCell(context, icon, selected == id, count, v -> select(id));
            }));
        }
        railAdapter.notifyDataSetChanged();
    }

    private View railCell(Context context, View icon, boolean isSelected, int unread, OnClickListener click) {
        final FrameLayout cell = new FrameLayout(context);
        cell.setLayoutParams(new RecyclerView.LayoutParams(dp(68), dp(58)));
        cell.addView(icon, LayoutHelper.createFrame(48, 48, Gravity.CENTER));
        if (isSelected || unread > 0) {
            final View pill = new View(context);
            pill.setBackground(round(0xFFFFFFFF, 3));
            cell.addView(pill, LayoutHelper.createFrame(4, isSelected ? 36 : 8, Gravity.LEFT | Gravity.CENTER_VERTICAL));
        }
        if (unread > 0) {
            cell.addView(badge(context, unread), LayoutHelper.createFrame(LayoutHelper.WRAP_CONTENT, 18, Gravity.RIGHT | Gravity.BOTTOM, 0, 0, 6, 2));
        }
        cell.setOnClickListener(click);
        return cell;
    }

    private void select(long id) {
        selected = id;
        tab = TAB_HOME;
        if (id < 0) {
            final TLRPC.Chat chat = controller().getChat(-id);
            if (ChatObject.isForum(chat)) {
                controller().getTopicsController().loadTopics(-id);
            }
        }
        refresh();
        list.scrollToPosition(0);
        list.setAlpha(0f);
        list.setTranslationX(dp(20));
        list.animate().alpha(1f).translationX(0).setDuration(180).start();
    }

    // ---------- channel list ----------

    private void buildList() {
        listRows.clear();
        titleAction.setVisibility(VISIBLE);
        title.setOnClickListener(null);
        rail.setVisibility(tab == TAB_HOME ? VISIBLE : GONE);
        if (tab == TAB_NOTIFY) {
            buildNotifications();
        } else if (tab == TAB_YOU) {
            buildYou();
        } else if (selected == 0 || controller().getChat(-selected) == null) {
            selected = 0;
            titleText.setText("Личные сообщения");
            titleAction.setText("✎");
            titleAction.setOnClickListener(v -> fragment.presentFragment(new ContactsActivity(new Bundle())));
            listRows.add(action("🔍  Поиск", v -> fragment.presentFragment(new DialogsActivity(null))));
            for (TLRPC.Dialog d : dialogs()) {
                if (isPrivate(d)) listRows.add(dialogRow(d));
            }
        } else {
            buildServer(-selected);
        }
        listAdapter.notifyDataSetChanged();
    }

    private void buildServer(long chatId) {
        final TLRPC.Chat chat = controller().getChat(chatId);
        titleText.setText(chat.title);
        titleAction.setText("⋮");
        final OnClickListener info = v -> {
            final Bundle args = new Bundle();
            args.putLong("chat_id", chatId);
            fragment.presentFragment(new ProfileActivity(args));
        };
        titleAction.setOnClickListener(info);
        title.setOnClickListener(info);

        if (ChatObject.isForum(chat)) {
            buildTopics(chatId);
            return;
        }
        final boolean channel = ChatObject.isChannelAndNotMegaGroup(chat);
        final TLRPC.Dialog dialog = controller().dialogs_dict.get(-chatId);
        final int unread = dialog == null ? 0 : dialog.unread_count;
        listRows.add(header("text", "Текстовые каналы"));
        if (!collapsed.contains("text")) {
            listRows.add(channelRow("#", channel ? "посты" : "общий", unread, v -> openChat(chatId)));
            final TLRPC.ChatFull full = controller().getChatFull(chatId);
            if (channel && full != null && full.linked_chat_id != 0 && controller().getChat(full.linked_chat_id) != null) {
                listRows.add(channelRow("#", "обсуждение", 0, v -> openChat(full.linked_chat_id)));
            }
        }
        if (chat.call_active) {
            listRows.add(header("voice", "Голосовые каналы"));
            listRows.add(channelRow("🔊", "Голосовой чат", 0, v -> openChat(chatId)));
        }
    }

    private void buildTopics(long chatId) {
        final ArrayList<TLRPC.TL_forumTopic> topics = controller().getTopicsController().getTopics(chatId);
        if (topics == null || topics.isEmpty()) {
            controller().getTopicsController().preloadTopics(chatId);
            listRows.add(channelRow("#", "загрузка тем…", 0, v -> openChat(chatId)));
            return;
        }
        final ArrayList<TLRPC.TL_forumTopic> rest = new ArrayList<>(topics);
        for (FeathCategories.Category category : FeathCategories.get(account, chatId)) {
            final ArrayList<TLRPC.TL_forumTopic> inside = new ArrayList<>();
            for (TLRPC.TL_forumTopic topic : topics) {
                if (category.topics.contains(topic.id)) {
                    inside.add(topic);
                    rest.remove(topic);
                }
            }
            addTopics(chatId, "c" + chatId + "_" + category.id, category.name, inside);
        }
        addTopics(chatId, "t" + chatId, "Текстовые каналы", rest);
    }

    private void addTopics(long chatId, String key, String name, ArrayList<TLRPC.TL_forumTopic> topics) {
        if (topics.isEmpty()) return;
        listRows.add(header(key, name));
        for (TLRPC.TL_forumTopic topic : topics) {
            // unread channels stay visible in a collapsed category
            if (collapsed.contains(key) && topic.unread_count == 0) continue;
            listRows.add(channelRow("#", topic.title, topic.unread_count, v -> ForumUtilities.openTopic(fragment, chatId, topic, 0)));
        }
    }

    private void buildNotifications() {
        titleText.setText("Уведомления");
        titleAction.setVisibility(GONE);
        for (TLRPC.Dialog d : dialogs()) {
            if (d.unread_mentions_count > 0 || d.unread_count > 0 && !controller().isDialogMuted(d.id, 0)) {
                listRows.add(dialogRow(d));
            }
        }
        if (listRows.isEmpty()) {
            listRows.add(new Row(context -> {
                final TextView text = label(context, "Новых уведомлений нет", 15, MUTED, false);
                text.setPadding(dp(10), dp(16), dp(10), dp(16));
                return text;
            }));
        }
    }

    private void buildYou() {
        titleText.setText("Ваш профиль");
        titleAction.setVisibility(GONE);
        final TLRPC.User me = UserConfig.getInstance(account).getCurrentUser();
        if (me != null) {
            listRows.add(new Row(context -> {
                final LinearLayout card = column(context);
                card.setBackground(round(CARD, 18));
                card.setPadding(dp(16), dp(16), dp(16), dp(16));
                card.addView(avatar(context, me, 40), LayoutHelper.createLinear(80, 80));
                final TextView name = label(context, UserObject.getUserName(me), 22, TEXT, true);
                name.setPadding(0, dp(10), 0, 0);
                card.addView(name);
                final String handle = UserObject.getPublicUsername(me);
                if (!TextUtils.isEmpty(handle)) {
                    card.addView(label(context, "@" + handle, 14, MUTED, false));
                }
                card.setLayoutParams(matchWidth());
                return card;
            }));
        }
        listRows.add(action("Мой профиль", v -> {
            final Bundle args = new Bundle();
            args.putLong("user_id", UserConfig.getInstance(account).getClientUserId());
            args.putBoolean("my_profile", true);
            fragment.presentFragment(new ProfileActivity(args));
        }));
        listRows.add(action("Настройки", v -> fragment.presentFragment(new SettingsActivity())));
        listRows.add(action("Настройки Feathgram", v -> fragment.presentFragment(new FeathgramSettingsActivity())));
        listRows.add(action("Контакты", v -> fragment.presentFragment(new ContactsActivity(new Bundle()))));
        listRows.add(action("Все чаты и поиск", v -> fragment.presentFragment(new DialogsActivity(null))));
    }

    // ---------- tabs ----------

    private void buildTabs() {
        tabs.removeAllViews();
        final String[] names = {"Главная", "Уведомления", "Вы"};
        final String[] icons = {"⌂", "◔", "☺"};
        for (int i = 0; i < names.length; i++) {
            final int index = i;
            final LinearLayout item = column(getContext());
            item.setGravity(Gravity.CENTER);
            final TextView icon = label(getContext(), icons[i], 20, tab == i ? TEXT : MUTED, false);
            icon.setGravity(Gravity.CENTER);
            item.addView(icon);
            final TextView name = label(getContext(), names[i], 11, tab == i ? TEXT : MUTED, tab == i);
            name.setGravity(Gravity.CENTER);
            item.addView(name);
            item.setOnClickListener(v -> {
                tab = index;
                refresh();
                list.scrollToPosition(0);
            });
            tabs.addView(item, LayoutHelper.createLinear(0, LayoutHelper.MATCH_PARENT, 1f));
        }
    }

    // ---------- rows ----------

    private void openChat(long chatId) {
        final Bundle args = new Bundle();
        args.putLong("chat_id", chatId);
        fragment.presentFragment(new ChatActivity(args));
    }

    private Row dialogRow(TLRPC.Dialog d) {
        final long id = d.id;
        final int unread = d.unread_count;
        return new Row(context -> {
            final TLObject peer;
            final String name;
            if (id > 0) {
                final TLRPC.User user = controller().getUser(id);
                peer = user;
                name = UserObject.isUserSelf(user) ? "Избранное" : UserObject.getUserName(user);
            } else {
                final TLRPC.Chat chat = controller().getChat(-id);
                peer = chat;
                name = chat == null ? "" : chat.title;
            }
            String last = "";
            final ArrayList<MessageObject> messages = controller().dialogMessage.get(id);
            if (messages != null && !messages.isEmpty() && messages.get(0).messageText != null) {
                last = messages.get(0).messageText.toString().replace('\n', ' ');
            }
            final LinearLayout line = new LinearLayout(context);
            line.setLayoutParams(matchWidth());
            line.setGravity(Gravity.CENTER_VERTICAL);
            line.setPadding(dp(8), dp(8), dp(8), dp(8));
            line.addView(avatar(context, peer, 20), LayoutHelper.createLinear(40, 40, 0, 0, 0, 10, 0));
            final LinearLayout texts = column(context);
            texts.addView(label(context, name, 15, TEXT, unread > 0));
            if (!TextUtils.isEmpty(last)) {
                texts.addView(label(context, last, 13, MUTED, false));
            }
            line.addView(texts, LayoutHelper.createLinear(0, LayoutHelper.WRAP_CONTENT, 1f));
            if (unread > 0) {
                line.addView(badge(context, unread), LayoutHelper.createLinear(LayoutHelper.WRAP_CONTENT, 18));
            }
            line.setOnClickListener(v -> {
                if (id > 0) {
                    final Bundle args = new Bundle();
                    args.putLong("user_id", id);
                    fragment.presentFragment(new ChatActivity(args));
                } else if (ChatObject.isForum(controller().getChat(-id))) {
                    select(id);
                } else {
                    openChat(-id);
                }
            });
            return line;
        });
    }

    private Row header(String key, String name) {
        return new Row(context -> {
            final TextView text = label(context, (collapsed.contains(key) ? "›  " : "⌄  ") + name.toUpperCase(), 12, MUTED, true);
            text.setLayoutParams(matchWidth());
            text.setPadding(dp(6), dp(14), dp(6), dp(6));
            text.setOnClickListener(v -> {
                if (!collapsed.remove(key)) collapsed.add(key);
                buildList();
            });
            return text;
        });
    }

    private Row channelRow(String sign, String name, int unread, OnClickListener click) {
        return new Row(context -> {
            final LinearLayout line = new LinearLayout(context);
            line.setLayoutParams(matchWidth());
            line.setGravity(Gravity.CENTER_VERTICAL);
            line.setPadding(dp(8), dp(10), dp(8), dp(10));
            final TextView hash = label(context, sign, sign.equals("#") ? 19 : 14, MUTED, false);
            hash.setGravity(Gravity.CENTER);
            line.addView(hash, LayoutHelper.createLinear(22, LayoutHelper.WRAP_CONTENT, 0, 0, 0, 8, 0));
            line.addView(label(context, name, 15, unread > 0 ? TEXT : MUTED, unread > 0), LayoutHelper.createLinear(0, LayoutHelper.WRAP_CONTENT, 1f));
            if (unread > 0) {
                line.addView(badge(context, unread), LayoutHelper.createLinear(LayoutHelper.WRAP_CONTENT, 18));
            }
            line.setOnClickListener(click);
            return line;
        });
    }

    private Row action(String name, OnClickListener click) {
        return new Row(context -> {
            final FrameLayout cell = new FrameLayout(context);
            cell.setLayoutParams(matchWidth());
            cell.setPadding(0, dp(6), 0, 0);
            final TextView text = label(context, name, 15, TEXT, false);
            text.setBackground(round(CARD, 10));
            text.setPadding(dp(14), dp(12), dp(14), dp(12));
            text.setOnClickListener(click);
            cell.addView(text, LayoutHelper.createFrame(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT));
            return cell;
        });
    }

    // ---------- small views ----------

    private View avatar(Context context, TLObject peer, int radius) {
        final BackupImageView image = new BackupImageView(context);
        final AvatarDrawable drawable = new AvatarDrawable();
        if (peer != null) {
            drawable.setInfo(account, peer);
            image.setForUserOrChat(peer, drawable);
        }
        image.setRoundRadius(dp(radius));
        return image;
    }

    private static TextView badge(Context context, int count) {
        final TextView badge = label(context, count > 999 ? "999+" : String.valueOf(count), 11, 0xFFFFFFFF, true);
        badge.setGravity(Gravity.CENTER);
        badge.setMinWidth(dp(18));
        badge.setPadding(dp(5), 0, dp(5), 0);
        badge.setBackground(round(DANGER, 9));
        return badge;
    }

    private static RecyclerView.LayoutParams matchWidth() {
        return new RecyclerView.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
    }

    private static LinearLayout column(Context context) {
        final LinearLayout layout = new LinearLayout(context);
        layout.setOrientation(LinearLayout.VERTICAL);
        return layout;
    }

    private static TextView label(Context context, String text, int size, int color, boolean bold) {
        final TextView view = new TextView(context);
        view.setText(text);
        view.setTextSize(TypedValue.COMPLEX_UNIT_DIP, size);
        view.setTextColor(color);
        view.setSingleLine(true);
        view.setEllipsize(TextUtils.TruncateAt.END);
        if (bold) view.setTypeface(AndroidUtilities.bold());
        return view;
    }

    private static GradientDrawable round(int color, int radius) {
        final GradientDrawable drawable = new GradientDrawable();
        drawable.setColor(color);
        drawable.setCornerRadius(dp(radius));
        return drawable;
    }

    private static RecyclerView recycler(Context context, Adapter adapter) {
        final RecyclerView view = new RecyclerView(context);
        view.setLayoutManager(new LinearLayoutManager(context));
        view.setItemAnimator(null);
        view.setAdapter(adapter);
        return view;
    }

    /** Every row is built by its factory inside a holder frame; only visible rows are created. */
    private static class Adapter extends RecyclerView.Adapter<RecyclerView.ViewHolder> {
        private final ArrayList<Row> rows;

        Adapter(ArrayList<Row> rows) {
            this.rows = rows;
        }

        @NonNull
        @Override
        public RecyclerView.ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            final FrameLayout frame = new FrameLayout(parent.getContext());
            frame.setLayoutParams(matchWidth());
            return new RecyclerView.ViewHolder(frame) {};
        }

        @Override
        public void onBindViewHolder(@NonNull RecyclerView.ViewHolder holder, int position) {
            final FrameLayout frame = (FrameLayout) holder.itemView;
            frame.removeAllViews();
            final View view = rows.get(position).factory.create(frame.getContext());
            final ViewGroup.LayoutParams params = view.getLayoutParams();
            frame.addView(view, new FrameLayout.LayoutParams(
                    params == null ? ViewGroup.LayoutParams.MATCH_PARENT : params.width,
                    params == null ? ViewGroup.LayoutParams.WRAP_CONTENT : params.height));
        }

        @Override
        public int getItemCount() {
            return rows.size();
        }
    }
}
