package org.telegram.ui;

import java.util.ArrayList;
import java.util.Arrays;

/** Sample data of the "servers" demo. It lives in memory only, nothing is sent anywhere. */
final class FeathServersData {

    static final int ONLINE = 0, IDLE = 1, BUSY = 2, OFFLINE = 3;
    static final String[] STATUS_NAMES = {"В сети", "Не активен", "Не беспокоить", "Не в сети"};
    static final int[] STATUS_COLORS = {0xFF3CC46E, 0xFFF0B232, 0xFFEF5A5A, 0xFF7D828C};

    static final class User {
        String name, tag, about, activity;
        final int color;
        int status;
        String role;

        User(String name, String tag, int color, int status, String activity, String role, String about) {
            this.name = name;
            this.tag = tag;
            this.color = color;
            this.status = status;
            this.activity = activity;
            this.role = role;
            this.about = about;
        }
    }

    static final class Message {
        final User author;
        final String text, time;
        final ArrayList<String> reactions = new ArrayList<>();

        Message(User author, String text, String time) {
            this.author = author;
            this.text = text;
            this.time = time;
        }
    }

    static final class Channel {
        final String name;
        final boolean voice;
        final User dm;
        final ArrayList<Message> messages = new ArrayList<>();
        final ArrayList<User> inVoice = new ArrayList<>();
        boolean unread;

        Channel(String name, boolean voice, User dm) {
            this.name = name;
            this.voice = voice;
            this.dm = dm;
        }

        Channel say(User user, String text, String time) {
            messages.add(new Message(user, text, time));
            return this;
        }
    }

    static final class Category {
        final String name;
        final ArrayList<Channel> channels = new ArrayList<>();
        boolean collapsed;

        Category(String name, Channel... list) {
            this.name = name;
            channels.addAll(Arrays.asList(list));
        }
    }

    static final class Server {
        final String name;
        final int color;
        final ArrayList<Category> categories = new ArrayList<>();
        final ArrayList<User> members = new ArrayList<>();

        Server(String name, int color) {
            this.name = name;
            this.color = color;
        }

        String letters() {
            final StringBuilder s = new StringBuilder();
            for (String word : name.trim().split("\\s+")) {
                if (s.length() < 2 && !word.isEmpty()) {
                    s.appendCodePoint(word.codePointAt(0));
                }
            }
            return s.toString().toUpperCase();
        }

        Channel firstText() {
            for (Category c : categories) {
                for (Channel ch : c.channels) {
                    if (!ch.voice) {
                        return ch;
                    }
                }
            }
            return null;
        }
    }

    static final User ME = new User("Ты", "feather_you", 0xFF5B7CFA, ONLINE, "", "Создатель", "Делаю мод Feathgram.");
    static final ArrayList<Server> servers = new ArrayList<>();
    static final ArrayList<Channel> directs = new ArrayList<>();

    static {
        final User fox = new User("NightFox", "nightfox", 0xFFE0745A, ONLINE, "Играет в Minecraft", "Модератор", "Ночью не сплю, днём тоже.");
        final User snow = new User("Снежок", "snezhok", 0xFF46A6D9, IDLE, "Слушает музыку", "Участник", "Люблю зиму.");
        final User pix = new User("Pixel", "pixel8", 0xFF9B6BE0, BUSY, "Рисует", "Дизайнер", "Пиксели наше всё.");
        final User dan = new User("Даня", "danya_dev", 0xFF4FB56B, ONLINE, "Visual Studio Code", "Разработчик", "Пишу на Python.");
        final User kir = new User("Кирилл", "kir", 0xFFD99A2B, OFFLINE, "", "Участник", "");
        final User mia = new User("Mia", "mia_sky", 0xFFD96BA0, OFFLINE, "", "Участник", "bonjour");

        final Server home = new Server("Feathgram Club", 0xFF2FA98C);
        final Channel voice1 = new Channel("Общий", true, null);
        voice1.inVoice.add(fox);
        voice1.inVoice.add(dan);
        final Channel general = new Channel("общий", false, null)
                .say(fox, "Всем привет! Кто уже поставил новую сборку?", "18:02")
                .say(dan, "Я. Рамки теперь двигаются", "18:03")
                .say(snow, "А снег в чатах это вообще кайф", "18:05")
                .say(pix, "Нарисовала новую иконку, скоро скину", "18:11");
        general.messages.get(1).reactions.add("🔥 3");
        final Channel news = new Channel("новости", false, null).say(dan, "Добавили плейлист и 4 новые иконки.", "17:40");
        news.unread = true;
        home.categories.add(new Category("Информация", news, new Channel("правила", false, null)
                .say(fox, "1. Без спама. 2. Без оскорблений. 3. Баги в #баги.", "10:00")));
        home.categories.add(new Category("Чаты", general,
                new Channel("баги", false, null).say(snow, "Нашёл баг: кот слишком милый на иконке", "16:20"),
                new Channel("идеи", false, null).say(pix, "Может, добавить темы для серверов?", "15:02")));
        home.categories.add(new Category("Голосовые", voice1, new Channel("Музыка", true, null), new Channel("AFK", true, null)));
        home.members.addAll(Arrays.asList(ME, fox, dan, snow, pix, kir, mia));
        servers.add(home);

        final Server games = new Server("Игровая база", 0xFF8A63D2);
        final Channel lfg = new Channel("поиск-тимы", false, null).say(fox, "Кто вечером в рейд?", "19:00").say(kir, "Я после восьми", "19:04");
        final Channel duo = new Channel("Дуо", true, null);
        duo.inVoice.add(snow);
        games.categories.add(new Category("Игры", lfg, new Channel("клипы", false, null)));
        games.categories.add(new Category("Голосовые", duo, new Channel("Сквад", true, null)));
        games.members.addAll(Arrays.asList(ME, fox, snow, kir));
        servers.add(games);

        final Server art = new Server("Пиксель Арт", 0xFFD0704C);
        art.categories.add(new Category("Галерея",
                new Channel("работы", false, null).say(pix, "Новая птичка готова", "12:30"),
                new Channel("советы", false, null)));
        art.members.addAll(Arrays.asList(ME, pix, mia));
        servers.add(art);

        for (User u : new User[]{fox, dan, snow, pix, mia}) {
            final Channel dm = new Channel(u.name, false, u);
            directs.add(dm);
        }
        directs.get(0).say(fox, "Зайдёшь в голосовой?", "18:30").unread = true;
        directs.get(1).say(dan, "Скинь конфиг сборки", "14:12").say(ME, "Лови", "14:15");
    }
}
