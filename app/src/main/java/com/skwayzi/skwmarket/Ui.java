package com.skwayzi.skwmarket;

import android.content.Context;
import android.graphics.drawable.GradientDrawable;
import android.widget.TextView;
import android.widget.Toast;

import com.skwayzi.skwmarket.core.compat.Verdict;

/** Small view helpers for the Legacy client sketch. */
@SuppressWarnings("deprecation")
final class Ui {

    private static final int[][] ICON_GRADIENTS = {
            {0xFF5B16B5, 0xFFD46BFF},
            {0xFF1E5AA8, 0xFF33B5E5},
            {0xFF4B6B00, 0xFF99CC00},
            {0xFF8A5A00, 0xFFFFBB33},
            {0xFF8E1B4F, 0xFFFF5C8A},
            {0xFF1F6F6A, 0xFF4DD0C8},
            {0xFF3E5BB5, 0xFF8AA6FF}
    };

    private Ui() {
    }

    static int dp(Context context, float value) {
        return (int) (value * context.getResources().getDisplayMetrics().density + 0.5f);
    }

    static void toast(Context context, int stringRes) {
        Toast.makeText(context, stringRes, Toast.LENGTH_SHORT).show();
    }

    /** Paints a rounded gradient tile with the first letter of the app name. */
    static void styleAppIcon(Context context, TextView view, String name, String key) {
        int index = (key.hashCode() & 0x7FFFFFFF) % ICON_GRADIENTS.length;
        GradientDrawable drawable = new GradientDrawable(
                GradientDrawable.Orientation.TL_BR, ICON_GRADIENTS[index]);
        drawable.setCornerRadius(dp(context, 12));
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
