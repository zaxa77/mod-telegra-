package org.telegram.ui;

import static org.telegram.messenger.AndroidUtilities.dp;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.graphics.Typeface;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.text.InputType;
import android.text.TextUtils;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewConfiguration;
import android.view.ViewGroup;
import android.view.WindowManager;
import android.view.inputmethod.EditorInfo;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import org.telegram.messenger.AndroidUtilities;
import org.telegram.ui.ActionBar.AlertDialog;
import org.telegram.ui.ActionBar.BaseFragment;
import org.telegram.ui.Components.LayoutHelper;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

/**
 * Demo: a community layout with servers, channels, chat, members and profiles.
 * Everything is sample data on the device; there is no network and no real voice.
 */
public class FeathServersActivity extends BaseFragment {

    // own palette
    private static final int RAIL = 0xFF101216, PANEL = 0xFF191C22, MAIN = 0xFF21252D, CARD = 0xFF2B303A,
            FIELD = 0xFF333945, TEXT = 0xFFE9EBF0, MUTED = 0xFF959BA8, ACCENT = 0xFF2FBF9B, DANGER = 0xFFEF5A5A;

    private static final int TAB_HOME = 0, TAB_NOTIFY = 1, TAB_YOU = 2;

    private FrameLayout root;
    private LinearLayout leftPane, chatPane, membersPane, rail, list, messages, tabs;
    private FrameLayout listHolder, overlay;
    private ScrollView messagesScroll;
    private TextView listTitle, chatTitle;
    private LinearLayout userPanel;
    private EditText input;

    private int tab = TAB_HOME;
    /** -1 is the direct messages screen. */
    private int server = 0;
    private FeathServersData.Channel channel, voice;
    private boolean chatOpen, membersOpen, micOff, deaf;

    @Override
    public boolean isSwipeBackEnabled(MotionEvent event) {
        return false;
    }

    @Override
    public boolean isLightStatusBar() {
        return false;
    }

    @Override
    public int getNavigationBarColor() {
        return RAIL;
    }

    @Override
    public boolean onBackPressed(boolean invoked) {
        if (overlay != null && overlay.getVisibility() == View.VISIBLE) {
            if (invoked) hideProfile();
            return false;
        }
        if (membersOpen) {
            if (invoked) showMembers(false);
            return false;
        }
        if (chatOpen) {
            if (invoked) showChat(false);
            return false;
        }
        return super.onBackPressed(invoked);
    }

    @Override
    public void onResume() {
        super.onResume();
        AndroidUtilities.requestAdjustResize(getParentActivity(), classGuid);
    }

    @Override
    public void onFragmentDestroy() {
        leaveVoice();
        super.onFragmentDestroy();
    }

    @Override
    public View createView(Context context) {
        actionBar.setAddToContainer(false);
        chatOpen = false;
        membersOpen = false;

        root = new Root(context);
        root.setBackgroundColor(RAIL);
        root.setPadding(0, AndroidUtilities.statusBarHeight, 0, 0);
        root.setClipToPadding(true);

        // left side: rail, channel list, bottom tabs
        leftPane = column(context);
        leftPane.setClickable(true);
        final LinearLayout top = new LinearLayout(context);
        final ScrollView railScroll = new ScrollView(context);
        railScroll.setVerticalScrollBarEnabled(false);
        rail = column(context);
        rail.setPadding(0, dp(8), 0, dp(8));
        railScroll.addView(rail);
        top.addView(railScroll, LayoutHelper.createLinear(68, LayoutHelper.MATCH_PARENT));

        listHolder = new FrameLayout(context);
        listHolder.setBackground(round(PANEL, 18, 0));
        final LinearLayout side = column(context);
        listTitle = label(context, "", 18, TEXT, true);
        listTitle.setPadding(dp(14), dp(16), dp(14), dp(12));
        side.addView(listTitle);
        final ScrollView listScroll = new ScrollView(context);
        listScroll.setVerticalScrollBarEnabled(false);
        list = column(context);
        list.setPadding(dp(6), 0, dp(6), dp(12));
        listScroll.addView(list);
        side.addView(listScroll, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, 0, 1f));
        userPanel = column(context);
        side.addView(userPanel);
        listHolder.addView(side);
        top.addView(listHolder, LayoutHelper.createLinear(0, LayoutHelper.MATCH_PARENT, 1f));
        leftPane.addView(top, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, 0, 1f));
        tabs = new LinearLayout(context);
        leftPane.addView(tabs, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, 58));
        root.addView(leftPane, LayoutHelper.createFrame(LayoutHelper.MATCH_PARENT, LayoutHelper.MATCH_PARENT));

        buildChat(context);
        root.addView(chatPane, LayoutHelper.createFrame(LayoutHelper.MATCH_PARENT, LayoutHelper.MATCH_PARENT));
        chatPane.setVisibility(View.GONE);

        membersPane = column(context);
        membersPane.setBackgroundColor(PANEL);
        membersPane.setClickable(true);
        membersPane.setVisibility(View.GONE);
        root.addView(membersPane, LayoutHelper.createFrame(280, LayoutHelper.MATCH_PARENT, Gravity.RIGHT));

        overlay = new FrameLayout(context);
        overlay.setBackgroundColor(0x99000000);
        overlay.setVisibility(View.GONE);
        overlay.setOnClickListener(v -> hideProfile());
        root.addView(overlay, LayoutHelper.createFrame(LayoutHelper.MATCH_PARENT, LayoutHelper.MATCH_PARENT));

        if (channel == null) {
            channel = FeathServersData.servers.get(0).categories.get(1).channels.get(0);
        }
        refresh();
        fragmentView = root;
        return root;
    }

    // ---------- left side ----------

    private void refresh() {
        buildRail();
        buildTabs();
        buildList();
        buildUserPanel();
    }

    private void buildRail() {
        final Context context = rail.getContext();
        rail.removeAllViews();
        rail.addView(railItem(context, "✉", ACCENT, server == -1, hasUnreadDirect(), v -> selectServer(-1)));
        final View line = new View(context);
        line.setBackgroundColor(FIELD);
        rail.addView(line, LayoutHelper.createLinear(32, 2, Gravity.CENTER_HORIZONTAL, 0, 4, 0, 4));
        for (int i = 0; i < FeathServersData.servers.size(); i++) {
            final int index = i;
            final FeathServersData.Server s = FeathServersData.servers.get(i);
            boolean unread = false;
            for (FeathServersData.Category c : s.categories) {
                for (FeathServersData.Channel ch : c.channels) unread |= ch.unread;
            }
            rail.addView(railItem(context, s.letters(), s.color, server == i, unread, v -> selectServer(index)));
        }
        rail.addView(railItem(context, "+", CARD, false, false, v -> ask("Новый сервер", "Название", "", name -> {
            final FeathServersData.Server s = new FeathServersData.Server(name, 0xFF4C8FD9);
            s.categories.add(new FeathServersData.Category("Текстовые каналы", new FeathServersData.Channel("общий", false, null)));
            s.categories.add(new FeathServersData.Category("Голосовые каналы", new FeathServersData.Channel("Общий", true, null)));
            s.members.add(FeathServersData.ME);
            FeathServersData.servers.add(s);
            selectServer(FeathServersData.servers.size() - 1);
        })));
    }

    private boolean hasUnreadDirect() {
        for (FeathServersData.Channel c : FeathServersData.directs) {
            if (c.unread) return true;
        }
        return false;
    }

    private View railItem(Context context, String text, int color, boolean selected, boolean unread, View.OnClickListener click) {
        final FrameLayout cell = new FrameLayout(context);
        final TextView icon = label(context, text, text.equals("+") ? 24 : 17, text.equals("+") ? ACCENT : 0xFFFFFFFF, true);
        icon.setGravity(Gravity.CENTER);
        icon.setBackground(round(color, selected ? 16 : 24, 0));
        cell.addView(icon, LayoutHelper.createFrame(48, 48, Gravity.CENTER));
        if (selected || unread) {
            final View pill = new View(context);
            pill.setBackground(round(0xFFFFFFFF, 3, 0));
            cell.addView(pill, LayoutHelper.createFrame(5, selected ? 36 : 8, Gravity.LEFT | Gravity.CENTER_VERTICAL, -2, 0, 0, 0));
        }
        cell.setOnClickListener(click);
        cell.setLayoutParams(new LinearLayout.LayoutParams(dp(68), dp(56)));
        return cell;
    }

    private void selectServer(int index) {
        server = index;
        tab = TAB_HOME;
        if (index >= 0) {
            channel = FeathServersData.servers.get(index).firstText();
        }
        refresh();
        list.setAlpha(0f);
        list.setTranslationX(dp(20));
        list.animate().alpha(1f).translationX(0).setDuration(180).start();
    }

    private void buildTabs() {
        final Context context = tabs.getContext();
        tabs.removeAllViews();
        final String[] names = {"Главная", "Уведомления", "Вы"};
        final int[] icons = {Glyph.HOME, Glyph.BELL, Glyph.PERSON};
        for (int i = 0; i < names.length; i++) {
            final int index = i;
            final LinearLayout item = column(context);
            item.setGravity(Gravity.CENTER);
            item.addView(new Glyph(context, icons[i], tab == i ? TEXT : MUTED), LayoutHelper.createLinear(26, 26, Gravity.CENTER_HORIZONTAL));
            final TextView name = label(context, names[i], 11, tab == i ? TEXT : MUTED, tab == i);
            name.setGravity(Gravity.CENTER);
            item.addView(name);
            item.setOnClickListener(v -> {
                tab = index;
                refresh();
            });
            tabs.addView(item, LayoutHelper.createLinear(0, LayoutHelper.MATCH_PARENT, 1f));
        }
    }

    private void buildList() {
        final Context context = list.getContext();
        list.removeAllViews();
        ((View) rail.getParent()).setVisibility(tab == TAB_HOME ? View.VISIBLE : View.GONE);
        if (tab == TAB_NOTIFY) {
            listTitle.setText("Уведомления");
            list.addView(row(context, avatar(context, FeathServersData.directs.get(0).dm, 40), "NightFox", "написал вам: Зайдёшь в голосовой?", false,
                    v -> openChannel(FeathServersData.directs.get(0))));
            final FeathServersData.Channel news = FeathServersData.servers.get(0).categories.get(0).channels.get(0);
            list.addView(row(context, avatar(context, news.messages.get(0).author, 40), "Feathgram Club · #новости", news.messages.get(0).text, false,
                    v -> openChannel(news)));
        } else if (tab == TAB_YOU) {
            listTitle.setText("Ваш профиль");
            list.addView(profileCard(context, FeathServersData.ME));
        } else if (server < 0) {
            listTitle.setText("Личные сообщения");
            for (FeathServersData.Channel dm : FeathServersData.directs) {
                final String last = dm.messages.isEmpty() ? FeathServersData.STATUS_NAMES[dm.dm.status] : dm.messages.get(dm.messages.size() - 1).text;
                list.addView(row(context, avatar(context, dm.dm, 40), dm.name, last, dm.unread, v -> openChannel(dm)));
            }
        } else {
            final FeathServersData.Server s = FeathServersData.servers.get(server);
            listTitle.setText(s.name);
            for (FeathServersData.Category category : s.categories) {
                addCategory(context, category);
            }
        }
    }

    private void addCategory(Context context, FeathServersData.Category category) {
        final LinearLayout head = new LinearLayout(context);
        head.setGravity(Gravity.CENTER_VERTICAL);
        final TextView name = label(context, (category.collapsed ? "›  " : "⌄  ") + category.name.toUpperCase(), 12, MUTED, true);
        name.setPadding(dp(6), dp(12), 0, dp(6));
        name.setOnClickListener(v -> {
            category.collapsed = !category.collapsed;
            buildList();
        });
        head.addView(name, LayoutHelper.createLinear(0, LayoutHelper.WRAP_CONTENT, 1f));
        final TextView add = label(context, "+", 20, MUTED, false);
        add.setPadding(dp(12), dp(8), dp(10), dp(4));
        add.setOnClickListener(v -> {
            final boolean voiceCategory = !category.channels.isEmpty() && category.channels.get(0).voice;
            ask(voiceCategory ? "Новый голосовой канал" : "Новый канал", "Название", "", text -> {
                category.channels.add(new FeathServersData.Channel(text, voiceCategory, null));
                category.collapsed = false;
                buildList();
            });
        });
        head.addView(add);
        list.addView(head);

        for (FeathServersData.Channel c : category.channels) {
            if (category.collapsed && !c.unread && c != voice) continue;
            final boolean selected = c == channel && !c.voice || c == voice;
            final LinearLayout line = new LinearLayout(context);
            line.setGravity(Gravity.CENTER_VERTICAL);
            line.setPadding(dp(8), dp(9), dp(8), dp(9));
            if (selected) line.setBackground(round(CARD, 8, 0));
            final int color = selected || c.unread ? TEXT : MUTED;
            if (c.voice) {
                line.addView(new Glyph(context, Glyph.SPEAKER, color), LayoutHelper.createLinear(20, 20, 0, 0, 0, 8, 0));
            } else {
                final TextView hash = label(context, "#", 19, MUTED, false);
                hash.setGravity(Gravity.CENTER);
                line.addView(hash, LayoutHelper.createLinear(20, LayoutHelper.WRAP_CONTENT, 0, 0, 0, 8, 0));
            }
            line.addView(label(context, c.name, 15, color, selected || c.unread), LayoutHelper.createLinear(0, LayoutHelper.WRAP_CONTENT, 1f));
            line.setOnClickListener(v -> {
                if (c.voice) joinVoice(c);
                else openChannel(c);
            });
            list.addView(line);
            if (c.voice) {
                for (FeathServersData.User u : c.inVoice) {
                    final LinearLayout user = new LinearLayout(context);
                    user.setGravity(Gravity.CENTER_VERTICAL);
                    user.setPadding(dp(36), dp(4), 0, dp(4));
                    user.addView(avatar(context, u, 24), LayoutHelper.createLinear(24, 24, 0, 0, 0, 8, 0));
                    user.addView(label(context, u.name, 14, MUTED, false));
                    user.setOnClickListener(v -> openProfile(u));
                    list.addView(user);
                }
            }
        }
    }

    private void joinVoice(FeathServersData.Channel c) {
        if (voice == c) return;
        leaveVoice();
        voice = c;
        c.inVoice.add(FeathServersData.ME);
        buildList();
        buildUserPanel();
    }

    private void leaveVoice() {
        if (voice != null) {
            voice.inVoice.remove(FeathServersData.ME);
            voice = null;
        }
    }

    private void buildUserPanel() {
        final Context context = userPanel.getContext();
        userPanel.removeAllViews();
        userPanel.setVisibility(tab == TAB_HOME ? View.VISIBLE : View.GONE);
        if (voice != null) {
            final LinearLayout call = new LinearLayout(context);
            call.setGravity(Gravity.CENTER_VERTICAL);
            call.setPadding(dp(12), dp(8), dp(8), dp(8));
            call.setBackgroundColor(0xFF15342D);
            final LinearLayout texts = column(context);
            texts.addView(label(context, "Голосовой подключён", 13, ACCENT, true));
            texts.addView(label(context, voice.name + " · демо, без звука", 12, MUTED, false));
            call.addView(texts, LayoutHelper.createLinear(0, LayoutHelper.WRAP_CONTENT, 1f));
            call.addView(button(context, Glyph.HANGUP, DANGER, v -> {
                leaveVoice();
                buildList();
                buildUserPanel();
            }), LayoutHelper.createLinear(36, 36));
            userPanel.addView(call);
        }
        final LinearLayout me = new LinearLayout(context);
        me.setGravity(Gravity.CENTER_VERTICAL);
        me.setPadding(dp(8), dp(8), dp(4), dp(8));
        me.setBackgroundColor(0xFF14171C);
        me.addView(avatar(context, FeathServersData.ME, 36), LayoutHelper.createLinear(36, 36, 0, 0, 0, 8, 0));
        final LinearLayout names = column(context);
        names.addView(label(context, FeathServersData.ME.name, 14, TEXT, true));
        names.addView(label(context, FeathServersData.STATUS_NAMES[FeathServersData.ME.status], 11, MUTED, false));
        names.setOnClickListener(v -> openProfile(FeathServersData.ME));
        me.addView(names, LayoutHelper.createLinear(0, LayoutHelper.WRAP_CONTENT, 1f));
        me.addView(button(context, micOff ? Glyph.MIC_OFF : Glyph.MIC, micOff ? DANGER : MUTED, v -> {
            micOff = !micOff;
            if (!micOff) deaf = false;
            buildUserPanel();
        }), LayoutHelper.createLinear(34, 34));
        me.addView(button(context, deaf ? Glyph.PHONES_OFF : Glyph.PHONES, deaf ? DANGER : MUTED, v -> {
            deaf = !deaf;
            micOff = deaf;
            buildUserPanel();
        }), LayoutHelper.createLinear(34, 34));
        me.addView(button(context, Glyph.GEAR, MUTED, v -> pickStatus()), LayoutHelper.createLinear(34, 34));
        userPanel.addView(me);
    }

    // ---------- chat ----------

    private void buildChat(Context context) {
        chatPane = column(context);
        chatPane.setBackgroundColor(MAIN);
        chatPane.setClickable(true);

        final LinearLayout header = new LinearLayout(context);
        header.setGravity(Gravity.CENTER_VERTICAL);
        header.setPadding(dp(6), 0, dp(6), 0);
        header.addView(button(context, Glyph.BACK, TEXT, v -> showChat(false)), LayoutHelper.createLinear(42, 42));
        chatTitle = label(context, "", 17, TEXT, true);
        chatTitle.setPadding(dp(8), 0, 0, 0);
        header.addView(chatTitle, LayoutHelper.createLinear(0, LayoutHelper.WRAP_CONTENT, 1f));
        header.addView(button(context, Glyph.PEOPLE, TEXT, v -> showMembers(!membersOpen)), LayoutHelper.createLinear(42, 42));
        chatPane.addView(header, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, 52));
        final View line = new View(context);
        line.setBackgroundColor(RAIL);
        chatPane.addView(line, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, 1));

        messagesScroll = new ScrollView(context);
        messagesScroll.setFillViewport(true);
        messages = column(context);
        messages.setGravity(Gravity.BOTTOM);
        messages.setPadding(0, dp(8), 0, dp(8));
        messagesScroll.addView(messages);
        chatPane.addView(messagesScroll, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, 0, 1f));

        final LinearLayout bar = new LinearLayout(context);
        bar.setGravity(Gravity.CENTER_VERTICAL);
        bar.setPadding(dp(10), dp(8), dp(8), dp(10));
        input = new EditText(context);
        input.setTextColor(TEXT);
        input.setHintTextColor(MUTED);
        input.setTextSize(15);
        input.setBackground(round(FIELD, 22, 0));
        input.setPadding(dp(16), dp(10), dp(16), dp(10));
        input.setMaxLines(4);
        input.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_CAP_SENTENCES | InputType.TYPE_TEXT_FLAG_MULTI_LINE);
        input.setImeOptions(EditorInfo.IME_FLAG_NO_EXTRACT_UI);
        bar.addView(input, LayoutHelper.createLinear(0, LayoutHelper.WRAP_CONTENT, 1f));
        final View send = button(context, Glyph.SEND, 0xFFFFFFFF, v -> {
            final String text = input.getText().toString().trim();
            if (text.isEmpty() || channel == null) return;
            channel.messages.add(new FeathServersData.Message(FeathServersData.ME, text, new SimpleDateFormat("HH:mm", Locale.getDefault()).format(new Date())));
            input.setText("");
            buildMessages();
        });
        send.setBackground(round(ACCENT, 22, 0));
        bar.addView(send, LayoutHelper.createLinear(44, 44, 0, 8, 0, 0, 0));
        chatPane.addView(bar);
    }

    private void openChannel(FeathServersData.Channel c) {
        channel = c;
        c.unread = false;
        input.setText("");
        refresh();
        showChat(true);
    }

    private void buildMessages() {
        final Context context = messages.getContext();
        messages.removeAllViews();
        chatTitle.setText(channel.dm != null ? "@ " + channel.name : "# " + channel.name);
        input.setHint(channel.dm != null ? "Написать @" + channel.name : "Написать в #" + channel.name);

        final LinearLayout intro = column(context);
        intro.setPadding(dp(14), dp(20), dp(14), dp(12));
        intro.addView(label(context, channel.dm != null ? channel.name : "Добро пожаловать в #" + channel.name, 22, TEXT, true));
        intro.addView(label(context, channel.dm != null ? "Начало вашей переписки." : "Это начало канала.", 13, MUTED, false));
        messages.addView(intro);

        FeathServersData.User previous = null;
        for (FeathServersData.Message m : channel.messages) {
            final boolean grouped = m.author == previous;
            previous = m.author;
            final LinearLayout item = new LinearLayout(context);
            item.setPadding(dp(12), dp(grouped ? 1 : 10), dp(12), dp(1));
            if (grouped) {
                item.addView(new View(context), LayoutHelper.createLinear(40, 1, 0, 0, 0, 12, 0));
            } else {
                final View a = avatar(context, m.author, 40);
                a.setOnClickListener(v -> openProfile(m.author));
                item.addView(a, LayoutHelper.createLinear(40, 40, 0, 0, 0, 12, 0));
            }
            final LinearLayout body = column(context);
            if (!grouped) {
                final LinearLayout who = new LinearLayout(context);
                who.addView(label(context, m.author.name, 15, m.author.color, true));
                final TextView time = label(context, m.time, 11, MUTED, false);
                time.setPadding(dp(8), dp(3), 0, 0);
                who.addView(time);
                body.addView(who);
            }
            final TextView text = label(context, m.text, 15, TEXT, false);
            text.setSingleLine(false);
            text.setEllipsize(null);
            body.addView(text);
            if (!m.reactions.isEmpty()) {
                final LinearLayout reactions = new LinearLayout(context);
                for (String r : m.reactions) {
                    final TextView chip = label(context, r, 13, TEXT, false);
                    chip.setPadding(dp(8), dp(3), dp(8), dp(3));
                    chip.setBackground(round(CARD, 8, ACCENT));
                    reactions.addView(chip, LayoutHelper.createLinear(LayoutHelper.WRAP_CONTENT, LayoutHelper.WRAP_CONTENT, 0, 0, 4, 6, 0));
                }
                body.addView(reactions);
            }
            item.addView(body, LayoutHelper.createLinear(0, LayoutHelper.WRAP_CONTENT, 1f));
            item.setOnLongClickListener(v -> {
                messageMenu(m);
                return true;
            });
            messages.addView(item);
        }
        messagesScroll.post(() -> messagesScroll.fullScroll(View.FOCUS_DOWN));
    }

    private void messageMenu(FeathServersData.Message m) {
        final CharSequence[] items = {"👍", "❤️", "😂", "🔥", "Удалить сообщение"};
        final AlertDialog.Builder builder = new AlertDialog.Builder(getParentActivity());
        builder.setItems(items, (dialog, which) -> {
            if (which == 4) {
                channel.messages.remove(m);
            } else {
                final String reaction = items[which] + " 1";
                if (!m.reactions.remove(reaction)) m.reactions.add(reaction);
            }
            buildMessages();
        });
        showDialog(builder.create());
    }

    private void showChat(boolean show) {
        if (show) {
            buildMessages();
        } else {
            AndroidUtilities.hideKeyboard(input);
            showMembers(false);
            refresh();
        }
        if (chatOpen == show) return;
        chatOpen = show;
        final int width = root.getWidth() > 0 ? root.getWidth() : AndroidUtilities.displaySize.x;
        chatPane.animate().cancel();
        if (show) {
            chatPane.setVisibility(View.VISIBLE);
            chatPane.setTranslationX(width);
            chatPane.animate().translationX(0).setDuration(220).withEndAction(null).start();
        } else {
            chatPane.animate().translationX(width).setDuration(200).withEndAction(() -> chatPane.setVisibility(View.GONE)).start();
        }
    }

    private void showMembers(boolean show) {
        if (membersOpen == show) return;
        membersOpen = show;
        membersPane.animate().cancel();
        if (show) {
            AndroidUtilities.hideKeyboard(input);
            buildMembers();
            membersPane.setVisibility(View.VISIBLE);
            membersPane.setTranslationX(dp(280));
            membersPane.animate().translationX(0).setDuration(200).withEndAction(null).start();
        } else {
            membersPane.animate().translationX(dp(280)).setDuration(180).withEndAction(() -> membersPane.setVisibility(View.GONE)).start();
        }
    }

    private void buildMembers() {
        final Context context = membersPane.getContext();
        membersPane.removeAllViews();
        final ScrollView scroll = new ScrollView(context);
        final LinearLayout all = column(context);
        all.setPadding(dp(8), dp(8), dp(8), dp(8));
        scroll.addView(all);
        membersPane.addView(scroll);

        final java.util.ArrayList<FeathServersData.User> users = new java.util.ArrayList<>();
        if (channel.dm != null) {
            users.add(FeathServersData.ME);
            users.add(channel.dm);
        } else {
            for (FeathServersData.Server s : FeathServersData.servers) {
                for (FeathServersData.Category c : s.categories) {
                    if (c.channels.contains(channel)) users.addAll(s.members);
                }
            }
        }
        for (int pass = 0; pass < 2; pass++) {
            final boolean offline = pass == 1;
            int count = 0;
            for (FeathServersData.User u : users) {
                if ((u.status == FeathServersData.OFFLINE) == offline) count++;
            }
            if (count == 0) continue;
            final TextView head = label(context, (offline ? "НЕ В СЕТИ — " : "В СЕТИ — ") + count, 12, MUTED, true);
            head.setPadding(dp(6), dp(12), 0, dp(6));
            all.addView(head);
            for (FeathServersData.User u : users) {
                if ((u.status == FeathServersData.OFFLINE) != offline) continue;
                final View cell = row(context, avatar(context, u, 36), u.name, u.activity, false, v -> openProfile(u));
                cell.setAlpha(offline ? .5f : 1f);
                all.addView(cell);
            }
        }
    }

    // ---------- profile ----------

    private View profileCard(Context context, FeathServersData.User u) {
        final boolean mine = u == FeathServersData.ME;
        final LinearLayout card = column(context);
        card.setBackground(round(CARD, 18, 0));
        final View banner = new View(context);
        final GradientDrawable gradient = new GradientDrawable(GradientDrawable.Orientation.TL_BR, new int[]{u.color, 0xFF232733});
        gradient.setCornerRadii(new float[]{dp(18), dp(18), dp(18), dp(18), 0, 0, 0, 0});
        banner.setBackground(gradient);
        card.addView(banner, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, 90));
        card.addView(avatar(context, u, 80), LayoutHelper.createLinear(80, 80, 0, 16, -40, 0, 0));

        final LinearLayout body = column(context);
        body.setPadding(dp(16), dp(8), dp(16), dp(16));
        body.addView(label(context, u.name, 22, TEXT, true));
        body.addView(label(context, u.tag, 13, MUTED, false));
        final String state = FeathServersData.STATUS_NAMES[u.status] + (TextUtils.isEmpty(u.activity) ? "" : " · " + u.activity);
        body.addView(label(context, state, 13, FeathServersData.STATUS_COLORS[u.status], false));
        body.addView(section(context, "ОБО МНЕ"));
        final TextView about = label(context, TextUtils.isEmpty(u.about) ? "—" : u.about, 14, TEXT, false);
        about.setSingleLine(false);
        body.addView(about);
        body.addView(section(context, "РОЛИ"));
        final TextView role = label(context, "●  " + u.role, 13, TEXT, false);
        role.setPadding(dp(10), dp(5), dp(10), dp(5));
        role.setBackground(round(FIELD, 8, 0));
        body.addView(role, LayoutHelper.createLinear(LayoutHelper.WRAP_CONTENT, LayoutHelper.WRAP_CONTENT));
        body.addView(section(context, "В FEATHGRAM С"));
        body.addView(label(context, "декабря 2026", 14, TEXT, false));

        if (mine) {
            body.addView(action(context, "Изменить имя", v -> ask("Имя", "Имя", u.name, text -> {
                u.name = text;
                hideProfile();
                refresh();
            })));
            body.addView(action(context, "Изменить «Обо мне»", v -> ask("Обо мне", "Пара слов", u.about, text -> {
                u.about = text;
                hideProfile();
                refresh();
            })));
            body.addView(action(context, "Сменить статус", v -> pickStatus()));
        } else {
            body.addView(action(context, "Написать сообщение", v -> {
                hideProfile();
                for (FeathServersData.Channel dm : FeathServersData.directs) {
                    if (dm.dm == u) {
                        showMembers(false);
                        openChannel(dm);
                        return;
                    }
                }
                final FeathServersData.Channel dm = new FeathServersData.Channel(u.name, false, u);
                FeathServersData.directs.add(dm);
                showMembers(false);
                openChannel(dm);
            }));
        }
        card.addView(body);
        return card;
    }

    private View section(Context context, String title) {
        final TextView view = label(context, title, 11, MUTED, true);
        view.setPadding(0, dp(12), 0, dp(4));
        return view;
    }

    private View action(Context context, String title, View.OnClickListener click) {
        final TextView view = label(context, title, 14, 0xFFFFFFFF, true);
        view.setGravity(Gravity.CENTER);
        view.setBackground(round(ACCENT, 10, 0));
        view.setPadding(0, dp(11), 0, dp(11));
        view.setOnClickListener(click);
        final LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        params.topMargin = dp(10);
        view.setLayoutParams(params);
        return view;
    }

    private void openProfile(FeathServersData.User u) {
        AndroidUtilities.hideKeyboard(input);
        overlay.removeAllViews();
        final ScrollView scroll = new ScrollView(overlay.getContext());
        final View card = profileCard(overlay.getContext(), u);
        card.setClickable(true);
        scroll.addView(card);
        overlay.addView(scroll, LayoutHelper.createFrame(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT, Gravity.BOTTOM, 8, 60, 8, 8));
        overlay.setVisibility(View.VISIBLE);
        overlay.setAlpha(0f);
        overlay.animate().alpha(1f).setDuration(160).withEndAction(null).start();
        scroll.setTranslationY(dp(120));
        scroll.animate().translationY(0).setDuration(220).start();
    }

    private void hideProfile() {
        overlay.animate().cancel();
        overlay.setVisibility(View.GONE);
        overlay.removeAllViews();
    }

    private void pickStatus() {
        final AlertDialog.Builder builder = new AlertDialog.Builder(getParentActivity());
        builder.setTitle("Статус");
        builder.setItems(FeathServersData.STATUS_NAMES, (dialog, which) -> {
            FeathServersData.ME.status = which;
            hideProfile();
            refresh();
        });
        showDialog(builder.create());
    }

    // ---------- helpers ----------

    private interface TextResult {
        void on(String text);
    }

    private void ask(String title, String hint, String value, TextResult result) {
        final EditText field = new EditText(getParentActivity());
        field.setHint(hint);
        field.setText(value);
        field.setSingleLine(true);
        field.setTextColor(org.telegram.ui.ActionBar.Theme.getColor(org.telegram.ui.ActionBar.Theme.key_dialogTextBlack));
        field.setHintTextColor(MUTED);
        final FrameLayout frame = new FrameLayout(getParentActivity());
        frame.addView(field, LayoutHelper.createFrame(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT, Gravity.TOP, 24, 0, 24, 0));
        final AlertDialog.Builder builder = new AlertDialog.Builder(getParentActivity());
        builder.setTitle(title);
        builder.setView(frame);
        builder.setPositiveButton("Готово", (dialog, which) -> {
            final String text = field.getText().toString().trim();
            if (!text.isEmpty()) result.on(text);
        });
        builder.setNegativeButton("Отмена", null);
        showDialog(builder.create());
    }

    private static LinearLayout column(Context context) {
        final LinearLayout view = new LinearLayout(context);
        view.setOrientation(LinearLayout.VERTICAL);
        return view;
    }

    private static TextView label(Context context, String text, int size, int color, boolean bold) {
        final TextView view = new TextView(context);
        view.setText(text);
        view.setTextSize(size);
        view.setTextColor(color);
        view.setSingleLine(true);
        view.setEllipsize(TextUtils.TruncateAt.END);
        if (bold) view.setTypeface(AndroidUtilities.bold());
        return view;
    }

    private static Drawable round(int color, int radius, int stroke) {
        final GradientDrawable drawable = new GradientDrawable();
        drawable.setColor(color);
        drawable.setCornerRadius(dp(radius));
        if (stroke != 0) drawable.setStroke(dp(1), stroke);
        return drawable;
    }

    private View row(Context context, View icon, String title, String subtitle, boolean unread, View.OnClickListener click) {
        final LinearLayout line = new LinearLayout(context);
        line.setGravity(Gravity.CENTER_VERTICAL);
        line.setPadding(dp(8), dp(8), dp(8), dp(8));
        final int size = icon.getTag() instanceof Integer ? (Integer) icon.getTag() : 40;
        line.addView(icon, LayoutHelper.createLinear(size, size, 0, 0, 0, 10, 0));
        final LinearLayout texts = column(context);
        texts.addView(label(context, title, 15, TEXT, true));
        if (!TextUtils.isEmpty(subtitle)) {
            texts.addView(label(context, subtitle, 12, unread ? TEXT : MUTED, unread));
        }
        line.addView(texts, LayoutHelper.createLinear(0, LayoutHelper.WRAP_CONTENT, 1f));
        line.setOnClickListener(click);
        return line;
    }

    private static View avatar(Context context, FeathServersData.User user, int size) {
        final View view = new View(context) {
            private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);

            @Override
            protected void onDraw(Canvas canvas) {
                final float r = getWidth() / 2f;
                paint.setColor(user.color);
                canvas.drawCircle(r, r, r, paint);
                paint.setColor(0xFFFFFFFF);
                paint.setTextAlign(Paint.Align.CENTER);
                paint.setTypeface(Typeface.DEFAULT_BOLD);
                paint.setTextSize(r * .9f);
                canvas.drawText(user.name.substring(0, user.name.offsetByCodePoints(0, 1)).toUpperCase(), r, r - (paint.ascent() + paint.descent()) / 2, paint);
                // status dot with a ring in the background color
                final float d = r * .3f, c = 2 * r - d - r * .04f;
                paint.setColor(PANEL);
                canvas.drawCircle(c, c, d + r * .08f, paint);
                paint.setColor(FeathServersData.STATUS_COLORS[user.status]);
                canvas.drawCircle(c, c, d, paint);
            }
        };
        view.setTag(size);
        return view;
    }

    private View button(Context context, int glyph, int color, View.OnClickListener click) {
        final Glyph view = new Glyph(context, glyph, color);
        view.inset = .22f;
        view.setOnClickListener(click);
        return view;
    }

    /** The demo's own line icons, drawn on a 24x24 grid. */
    private static class Glyph extends View {
        static final int HOME = 0, BELL = 1, PERSON = 2, SPEAKER = 3, MIC = 4, MIC_OFF = 5, PHONES = 6, PHONES_OFF = 7,
                GEAR = 8, HANGUP = 9, BACK = 10, PEOPLE = 11, SEND = 12;

        private final int type;
        private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Path path = new Path();
        private final RectF rect = new RectF();
        float inset;

        Glyph(Context context, int type, int color) {
            super(context);
            this.type = type;
            paint.setColor(color);
            paint.setStyle(Paint.Style.STROKE);
            paint.setStrokeWidth(2f);
            paint.setStrokeCap(Paint.Cap.ROUND);
            paint.setStrokeJoin(Paint.Join.ROUND);
        }

        @Override
        protected void onDraw(Canvas canvas) {
            final float size = Math.min(getWidth(), getHeight()) * (1f - 2 * inset);
            canvas.translate((getWidth() - size) / 2, (getHeight() - size) / 2);
            canvas.scale(size / 24f, size / 24f);
            path.rewind();
            switch (type) {
                case HOME:
                    path.moveTo(3, 11);
                    path.lineTo(12, 4);
                    path.lineTo(21, 11);
                    path.moveTo(6, 10);
                    path.lineTo(6, 20);
                    path.lineTo(18, 20);
                    path.lineTo(18, 10);
                    break;
                case BELL:
                    path.moveTo(5, 17);
                    path.lineTo(19, 17);
                    path.lineTo(17, 14);
                    path.lineTo(17, 10);
                    path.cubicTo(17, 3, 7, 3, 7, 10);
                    path.lineTo(7, 14);
                    path.close();
                    path.moveTo(10, 20);
                    path.lineTo(14, 20);
                    break;
                case PERSON:
                    path.addCircle(12, 8, 4, Path.Direction.CW);
                    rect.set(4, 14, 20, 28);
                    path.addArc(rect, 180, 180);
                    break;
                case SPEAKER:
                    path.moveTo(4, 9);
                    path.lineTo(8, 9);
                    path.lineTo(13, 4);
                    path.lineTo(13, 20);
                    path.lineTo(8, 15);
                    path.lineTo(4, 15);
                    path.close();
                    rect.set(10, 7, 20, 17);
                    path.addArc(rect, -50, 100);
                    break;
                case MIC:
                case MIC_OFF:
                    rect.set(9, 3, 15, 14);
                    path.addRoundRect(rect, 3, 3, Path.Direction.CW);
                    rect.set(5, 5, 19, 18);
                    path.addArc(rect, 10, 160);
                    path.moveTo(12, 18);
                    path.lineTo(12, 21);
                    break;
                case PHONES:
                case PHONES_OFF:
                    rect.set(4, 4, 20, 20);
                    path.addArc(rect, 180, 180);
                    path.moveTo(4, 12);
                    path.lineTo(4, 19);
                    path.lineTo(7, 19);
                    path.lineTo(7, 14);
                    path.lineTo(4, 14);
                    path.moveTo(20, 12);
                    path.lineTo(20, 19);
                    path.lineTo(17, 19);
                    path.lineTo(17, 14);
                    path.lineTo(20, 14);
                    break;
                case GEAR:
                    path.addCircle(12, 12, 3, Path.Direction.CW);
                    path.addCircle(12, 12, 7, Path.Direction.CW);
                    for (int i = 0; i < 8; i++) {
                        final float cos = (float) Math.cos(i * Math.PI / 4), sin = (float) Math.sin(i * Math.PI / 4);
                        path.moveTo(12 + 7 * cos, 12 + 7 * sin);
                        path.lineTo(12 + 10 * cos, 12 + 10 * sin);
                    }
                    break;
                case HANGUP:
                    path.moveTo(3, 15);
                    path.cubicTo(7, 8, 17, 8, 21, 15);
                    path.moveTo(3, 15);
                    path.lineTo(7, 17);
                    path.moveTo(21, 15);
                    path.lineTo(17, 17);
                    break;
                case BACK:
                    path.moveTo(11, 5);
                    path.lineTo(4, 12);
                    path.lineTo(11, 19);
                    path.moveTo(4, 12);
                    path.lineTo(20, 12);
                    break;
                case PEOPLE:
                    path.addCircle(9, 8, 3.5f, Path.Direction.CW);
                    rect.set(2, 14, 16, 26);
                    path.addArc(rect, 180, 180);
                    path.addCircle(17, 9, 2.5f, Path.Direction.CW);
                    path.moveTo(18, 14);
                    path.cubicTo(21, 15, 22, 17, 22, 20);
                    break;
                case SEND:
                    path.moveTo(4, 4);
                    path.lineTo(21, 12);
                    path.lineTo(4, 20);
                    path.lineTo(7, 12);
                    path.close();
                    path.moveTo(7, 12);
                    path.lineTo(14, 12);
                    break;
            }
            if (type == MIC_OFF || type == PHONES_OFF) {
                path.moveTo(3, 3);
                path.lineTo(21, 21);
            }
            canvas.drawPath(path, paint);
        }
    }

    /** Horizontal swipes: list and chat, chat and members. */
    private class Root extends FrameLayout {
        private float downX, downY;
        private boolean swiping;

        Root(Context context) {
            super(context);
        }

        @Override
        public boolean onInterceptTouchEvent(MotionEvent event) {
            if (overlay.getVisibility() == VISIBLE) return false;
            if (event.getAction() == MotionEvent.ACTION_DOWN) {
                downX = event.getX();
                downY = event.getY();
                swiping = false;
            } else if (event.getAction() == MotionEvent.ACTION_MOVE && !swiping) {
                final float dx = event.getX() - downX, dy = event.getY() - downY;
                if (Math.abs(dx) > ViewConfiguration.get(getContext()).getScaledTouchSlop() * 2 && Math.abs(dx) > Math.abs(dy) * 1.5f) {
                    swiping = true;
                    if (dx > 0) {
                        if (membersOpen) showMembers(false);
                        else if (chatOpen) showChat(false);
                    } else {
                        if (chatOpen) showMembers(true);
                        else if (tab == TAB_HOME && channel != null) openChannel(channel);
                    }
                    return true;
                }
            }
            return false;
        }

        @Override
        public boolean onTouchEvent(MotionEvent event) {
            return true;
        }
    }
}
