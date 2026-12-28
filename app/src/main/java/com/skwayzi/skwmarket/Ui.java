package com.skwayzi.skwmarket;

import android.content.Context;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;
import android.widget.Toast;

import com.skwayzi.skwmarket.core.compat.Verdict;

import java.io.File;
import java.util.HashMap;
import java.util.Map;

/** Small view helpers for the Legacy client. */
@SuppressWarnings("deprecation")
final class Ui {

    private static final int[] ICON_COLORS = {
            0xFF757575,
            0xFF2F628F,
            0xFF55743A,
            0xFF9A6A18,
            0xFF8F3C61,
            0xFF2D7771,
            0xFF4A5FA5
    };

    private static final String[] ROBOTO_FILES = {
            "Roboto-Regular.ttf", "Roboto-Bold.ttf",
            "Roboto-Italic.ttf", "Roboto-BoldItalic.ttf"
    };
    private static final Map<Integer, Typeface> SYSTEM_TYPEFACES =
            new HashMap<Integer, Typeface>();

    private Ui() {
    }

    /** Forces standard sans-serif (Roboto where present) regardless of a custom device font. */
    static Typeface systemTypeface(int style) {
        final int key = style & (Typeface.BOLD | Typeface.ITALIC);
        synchronized (SYSTEM_TYPEFACES) {
            Typeface cached = SYSTEM_TYPEFACES.get(Integer.valueOf(key));
            if (cached != null) {
                return cached;
            }
            Typeface created = null;
            try {
                File file = new File("/system/fonts/" + ROBOTO_FILES[key]);
                if (file.exists()) {
                    created = Typeface.createFromFile(file);
                }
            } catch (Throwable ignored) {
            }
            if (created == null) {
                created = Typeface.create(Typeface.SANS_SERIF, key);
            }
            SYSTEM_TYPEFACES.put(Integer.valueOf(key), created);
            return created;
        }
    }

    /** Applies the standard system sans-serif typeface to every TextView in a view tree. */
    static void applySystemFont(View view) {
        if (view == null) {
            return;
        }
        if (view instanceof TextView) {
            TextView text = (TextView) view;
            Typeface current = text.getTypeface();
            int style = current == null ? Typeface.NORMAL : current.getStyle();
            text.setTypeface(systemTypeface(style));
        }
        if (view instanceof ViewGroup) {
            ViewGroup group = (ViewGroup) view;
            int count = group.getChildCount();
            for (int i = 0; i < count; i++) {
                applySystemFont(group.getChildAt(i));
            }
        }
    }

    static int dp(Context context, float value) {
        return (int) (value * context.getResources().getDisplayMetrics().density + 0.5f);
    }

    static void toast(Context context, int stringRes) {
        Toast.makeText(context, stringRes, Toast.LENGTH_SHORT).show();
    }

    /** Paints a restrained app icon tile with the first letter of the app name. */
    static void styleAppIcon(Context context, TextView view, String name, String key) {
        int index = (key.hashCode() & 0x7FFFFFFF) % ICON_COLORS.length;
        GradientDrawable drawable = new GradientDrawable();
        drawable.setColor(ICON_COLORS[index]);
        drawable.setCornerRadius(dp(context, 6));
        view.setBackgroundDrawable(drawable);
        view.setText(initial(name));
    }

    static String initial(String name) {
        if (name == null) {
            return "?";
        }
        String trimmed = name.trim();
        if (trimmed.length() == 0) {
            return "?";
        }
        return trimmed.substring(0, 1).toUpperCase();
    }

    static void applyVerdictBadge(Context context, TextView badge, Verdict verdict) {
        if (verdict == Verdict.COMPATIBLE) {
            badge.setText(R.string.badge_ok);
            badge.setTextColor(context.getResources().getColor(R.color.success));
            badge.setBackgroundResource(R.drawable.bg_badge_ok);
        } else if (verdict == Verdict.WARNINGS) {
            badge.setText(R.string.badge_warn);
            badge.setTextColor(context.getResources().getColor(R.color.warning));
            badge.setBackgroundResource(R.drawable.bg_badge_warn);
        } else {
            badge.setText(R.string.badge_bad);
            badge.setTextColor(context.getResources().getColor(R.color.error));
            badge.setBackgroundResource(R.drawable.bg_badge_bad);
        }
    }

    static int compatTitleRes(Verdict verdict) {
        if (verdict == Verdict.COMPATIBLE) {
            return R.string.details_compat_ok;
        }
        if (verdict == Verdict.WARNINGS) {
            return R.string.details_compat_warn;
        }
        return R.string.details_compat_bad;
    }
}
