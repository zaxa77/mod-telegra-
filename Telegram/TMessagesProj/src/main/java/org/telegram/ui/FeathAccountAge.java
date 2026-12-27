package org.telegram.ui;

import android.content.Context;
import android.content.SharedPreferences;

import org.telegram.messenger.ApplicationLoader;
import org.telegram.messenger.FeathConfig;
import org.telegram.messenger.LocaleController;
import org.telegram.messenger.R;
import org.telegram.tgnet.TLRPC;

import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Locale;

/**
 * Feathgram: registration date and account age in the profile.
 * Telegram tells the real month only in some cases (registration_month, "MM.yyyy"); otherwise it is
 * estimated from the id and marked with "≈".
 */
final class FeathAccountAge {

    /** {id, year, month}: rough points of the id growth, ids in between are interpolated. */
    private static final long[][] POINTS = {
            {1_000_000L, 2013, 9}, {50_000_000L, 2014, 7}, {100_000_000L, 2015, 3}, {150_000_000L, 2015, 12},
            {200_000_000L, 2016, 5}, {300_000_000L, 2016, 12}, {400_000_000L, 2017, 7}, {600_000_000L, 2018, 7},
            {800_000_000L, 2019, 7}, {1_000_000_000L, 2019, 12}, {1_500_000_000L, 2020, 11}, {2_000_000_000L, 2021, 10},
            {5_000_000_000L, 2021, 12}, {5_500_000_000L, 2022, 6}, {6_000_000_000L, 2023, 3}, {6_500_000_000L, 2023, 8},
            {7_000_000_000L, 2024, 2}, {7_500_000_000L, 2024, 9}, {8_000_000_000L, 2025, 4}, {8_500_000_000L, 2025, 11}
    };

    /** Months counted from year 0, so that they can be subtracted. */
    private static int parse(String value) {
        if (value == null) {
            return -1;
        }
        final String[] parts = value.split("\\.");
        try {
            return Integer.parseInt(parts[1]) * 12 + Integer.parseInt(parts[0]) - 1;
        } catch (RuntimeException e) {
            return -1;
        }
    }

    /**
     * The month Telegram told us, or -1. Telegram sends it only now and then (it goes away once the
     * chat is accepted), so it is remembered on the device.
     */
    private static int realMonth(long id, TLRPC.UserFull info) {
        final SharedPreferences prefs = ApplicationLoader.applicationContext.getSharedPreferences("feathregdates", Context.MODE_PRIVATE);
        final String key = String.valueOf(id);
        if (info != null && info.settings != null) {
            final int month = parse(info.settings.registration_month);
            if (month >= 0) {
                if (!info.settings.registration_month.equals(prefs.getString(key, null))) {
                    prefs.edit().putString(key, info.settings.registration_month).apply();
                }
                return month;
            }
        }
        return parse(prefs.getString(key, null));
    }

    private static int now() {
        final Calendar c = Calendar.getInstance();
        return c.get(Calendar.YEAR) * 12 + c.get(Calendar.MONTH);
    }

    private static int month(long[] point) {
        return (int) (point[1] * 12 + point[2] - 1);
    }

    private static int estimate(long id) {
        if (id <= POINTS[0][0]) {
            return month(POINTS[0]);
        }
        for (int i = 1; i < POINTS.length; i++) {
            if (id <= POINTS[i][0]) {
                final double part = (double) (id - POINTS[i - 1][0]) / (POINTS[i][0] - POINTS[i - 1][0]);
                return (int) Math.round(month(POINTS[i - 1]) + part * (month(POINTS[i]) - month(POINTS[i - 1])));
            }
        }
        // newer than the last point: keep the last known pace, never in the future
        final long[] a = POINTS[POINTS.length - 2], b = POINTS[POINTS.length - 1];
        final double pace = (double) (month(b) - month(a)) / (b[0] - a[0]);
        return (int) Math.min(now(), Math.round(month(b) + (id - b[0]) * pace));
    }

    static boolean isExact(long id, TLRPC.UserFull info) {
        return realMonth(id, info) >= 0;
    }

    private static int registered(long id, TLRPC.UserFull info) {
        final int real = realMonth(id, info);
        return real >= 0 ? real : estimate(id);
    }

    static String date(long id, TLRPC.UserFull info) {
        final int month = registered(id, info);
        final Calendar c = Calendar.getInstance();
        c.clear();
        c.set(month / 12, month % 12, 1);
        final Locale locale = LocaleController.getInstance().getCurrentLocale();
        final String text = new SimpleDateFormat("LLLL yyyy", locale).format(c.getTime());
        return isExact(id, info) ? text : "≈ " + text;
    }

    static String age(long id, TLRPC.UserFull info) {
        final int months = Math.max(0, now() - registered(id, info));
        if (months == 0) {
            return FeathConfig.str(R.string.FeathAgeNew);
        }
        final boolean ru = "ru".equals(LocaleController.getInstance().getCurrentLocale().getLanguage());
        final int y = months / 12, m = months % 12;
        final StringBuilder s = new StringBuilder();
        if (y > 0) {
            s.append(y).append(' ').append(ru ? plural(y, "год", "года", "лет") : y == 1 ? "year" : "years");
        }
        if (m > 0) {
            if (s.length() > 0) s.append(' ');
            s.append(m).append(' ').append(ru ? plural(m, "месяц", "месяца", "месяцев") : m == 1 ? "month" : "months");
        }
        return (isExact(id, info) ? "" : "≈ ") + s;
    }

    private static String plural(int n, String one, String few, String many) {
        final int d = n % 10, h = n % 100;
        if (d == 1 && h != 11) return one;
        return d >= 2 && d <= 4 && (h < 12 || h > 14) ? few : many;
    }
}
