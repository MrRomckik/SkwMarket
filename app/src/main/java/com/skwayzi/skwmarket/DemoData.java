package com.skwayzi.skwmarket;

import android.content.Context;

import com.skwayzi.skwmarket.core.catalog.AppEntry;
import com.skwayzi.skwmarket.core.catalog.AppVersion;
import com.skwayzi.skwmarket.core.catalog.CatalogIndex;
import com.skwayzi.skwmarket.core.protocol.DeviceSnapshot;
import com.skwayzi.skwmarket.core.protocol.Rank;
import com.skwayzi.skwmarket.core.protocol.Review;
import com.skwayzi.skwmarket.core.protocol.UserPublic;
import com.skwayzi.skwmarket.core.protocol.WorksResult;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Demo content for the UI sketch. Compatibility verdicts, version selection and the
 * update plan are computed by the real core for the actual device profile; only the
 * catalog entries, chats and reviews are placeholders until the server is connected.
 */
final class DemoData {

    private static final long ONE_MB = 1024L * 1024L;
    private static final String DEMO_SHA =
            "0000000000000000000000000000000000000000000000000000000000000000";
    private static final String DEMO_SIGNER =
            "1111111111111111111111111111111111111111111111111111111111111111";

    private DemoData() {
    }

    private static AppVersion.Builder ver(int code, String name, int minSdk, double sizeMb) {
        return AppVersion.builder()
                .versionCode(code)
                .versionName(name)
                .minSdk(minSdk)
                .size((long) (sizeMb * ONE_MB))
                .apk("demo_" + code + ".apk")
                .sha256(DEMO_SHA)
                .signerSha256(DEMO_SIGNER);
    }

    static CatalogIndex buildCatalog(Context context) {
        AppEntry skw = AppEntry.builder()
                .packageName("com.skwayzi.skwmarket")
                .name(context.getString(R.string.demo_app_skw_name))
                .summary(context.getString(R.string.demo_app_skw_summary))
                .category("system")
                .license("GPL-3.0")
                .version(ver(1, "1.0", 8, 3.2).build())
                .version(ver(2, "1.1", 8, 3.4).build())
                .build();

        AppEntry retropod = AppEntry.builder()
                .packageName("org.retropod.player")
                .name(context.getString(R.string.demo_app_retropod_name))
                .summary(context.getString(R.string.demo_app_retropod_summary))
                .category("media")
                .license("GPL-3.0")
                .version(ver(6, "2.0", 8, 1.8).build())
                .version(ver(9, "2.4", 14, 2.1).build())
                .build();

        AppEntry terminal = AppEntry.builder()
                .packageName("org.term.emu")
                .name(context.getString(R.string.demo_app_terminal_name))
                .summary(context.getString(R.string.demo_app_terminal_summary))
                .category("tools")
                .license("Apache-2.0")
                .version(ver(71, "1.0.71", 4, 1.1).build())
                .build();

        AppEntry radio = AppEntry.builder()
                .packageName("com.oldradio.fm")
                .name(context.getString(R.string.demo_app_radio_name))
                .summary(context.getString(R.string.demo_app_radio_summary))
                .category("media")
                .license("MIT")
                .version(ver(12, "1.4", 8, 2.9).maxSdk(Integer.valueOf(19)).build())
                .build();

        AppEntry pixel = AppEntry.builder()
                .packageName("org.pixel.quest")
                .name(context.getString(R.string.demo_app_pixel_name))
                .summary(context.getString(R.string.demo_app_pixel_summary))
                .category("games")
                .license("CC-BY-SA-4.0")
                .version(ver(3, "1.0", 8, 14.0)
                        .minRamMb(Integer.valueOf(256))
                        .densities(Arrays.asList(Integer.valueOf(160), Integer.valueOf(240)))
                        .build())
                .build();

        AppEntry racer = AppEntry.builder()
                .packageName("org.arm.racer")
                .name(context.getString(R.string.demo_app_racer_name))
                .summary(context.getString(R.string.demo_app_racer_summary))
                .category("games")
                .license("GPL-2.0")
                .version(ver(5, "1.1", 8, 8.4)
                        .nativeCode(true)
                        .abis(Arrays.asList("armeabi", "armeabi-v7a"))
                        .build())
                .build();

        AppEntry firechat = AppEntry.builder()
                .packageName("com.firechat.messenger")
                .name(context.getString(R.string.demo_app_firechat_name))
                .summary(context.getString(R.string.demo_app_firechat_summary))
                .category("internet")
                .license("MPL-2.0")
                .version(ver(20, "2.0", 8, 3.0).build())
                .version(ver(24, "2.4", 23, 4.2).build())
                .build();

        AppEntry notes = AppEntry.builder()
                .packageName("org.simple.notes")
                .name(context.getString(R.string.demo_app_notes_name))
                .summary(context.getString(R.string.demo_app_notes_summary))
                .category("tools")
                .license("MIT")
                .version(ver(7, "1.3", 4, 0.9).minRamMb(Integer.valueOf(1024)).build())
                .build();

        return CatalogIndex.builder()
                .repoId("demo")
                .repoName("SkwMarket Demo")
                .generatedAt(0L)
                .app(skw)
                .app(retropod)
                .app(terminal)
                .app(radio)
                .app(pixel)
                .app(racer)
                .app(firechat)
                .app(notes)
                .build();
    }

    /** Packages "installed" on the demo device, feeding the real UpdatePlan. */
    static Map<String, Integer> installedVersions() {
        Map<String, Integer> map = new LinkedHashMap<String, Integer>();
        map.put("com.skwayzi.skwmarket", Integer.valueOf(1));
        map.put("org.retropod.player", Integer.valueOf(6));
        map.put("com.oldradio.fm", Integer.valueOf(10));
        map.put("org.pixel.quest", Integer.valueOf(1));
        map.put("org.arm.racer", Integer.valueOf(4));
        map.put("com.firechat.messenger", Integer.valueOf(20));
        return map;
    }

    /** Demo reviews; every review carries a device snapshot as the product requires. */
    static List<Review> reviewsFor(Context context, String packageName, int versionCode) {
        List<Review> reviews = new ArrayList<Review>();
        DeviceSnapshot desire = new DeviceSnapshot("HTC", "Desire", 10, "2.3.3", "armeabi-v7a");
        DeviceSnapshot galaxy = new DeviceSnapshot("Samsung", "GT-I9000", 10, "2.3.6", "armeabi-v7a");

        UserPublic roman = new UserPublic(2L, context.getString(R.string.review_demo_1_author),
                Rank.MEMBER, null, false, 1780000000L);
        UserPublic vitaly = new UserPublic(3L, context.getString(R.string.review_demo_2_author),
                Rank.NEWBIE, null, false, 1785000000L);

        reviews.add(Review.builder()
                .id(101L)
                .appPackage(packageName)
                .versionCode(versionCode)
                .author(roman)
                .rating(5)
                .works(WorksResult.STARTED)
                .text(context.getString(R.string.review_demo_1_text))
                .device(desire)
                .createdAt(1790000000L)
                .build());

        reviews.add(Review.builder()
                .id(102L)
                .appPackage(packageName)
                .versionCode(versionCode)
                .author(vitaly)
                .rating(4)
                .works(WorksResult.PARTIAL)
                .text(context.getString(R.string.review_demo_2_text))
                .device(galaxy)
                .createdAt(1790500000L)
                .build());
        return reviews;
    }

    // ---- Chats -----------------------------------------------------------------

    static final class DemoMessage {
        static final int KIND_IN = 0;
        static final int KIND_OUT = 1;
        static final int KIND_SYSTEM = 2;

        final int kind;
        final String author;
        final String text;

        private DemoMessage(int kind, String author, String text) {
            this.kind = kind;
            this.author = author;
            this.text = text;
        }
    }

    static final class DemoChat {
        final String title;
        final String subtitle;
        final String listPreview;
        final String time;
        final String letter;
        final int avatarRes;
        int unread;
        final List<DemoMessage> messages;

        DemoChat(String title, String subtitle, String listPreview, String time,
                 String letter, int avatarRes, int unread, List<DemoMessage> messages) {
            this.title = title;
            this.subtitle = subtitle;
            this.listPreview = listPreview;
            this.time = time;
            this.letter = letter;
            this.avatarRes = avatarRes;
            this.unread = unread;
            this.messages = messages;
        }
    }

    private static DemoMessage in(String author, String text) {
        return new DemoMessage(DemoMessage.KIND_IN, author, text);
    }

    private static DemoMessage out(String text) {
        return new DemoMessage(DemoMessage.KIND_OUT, null, text);
    }

    private static DemoMessage system(String text) {
        return new DemoMessage(DemoMessage.KIND_SYSTEM, null, text);
    }

    /** Support chat: user message goes out, admin answer arrives from Telegram. */
    static DemoChat supportChat(Context context) {
        List<DemoMessage> messages = new ArrayList<DemoMessage>();
        messages.add(system(context.getString(R.string.chat_system_support_greeting)));
        messages.add(out(context.getString(R.string.chat_user_support_message)));
        messages.add(in(context.getString(R.string.chat_author_support),
                context.getString(R.string.chat_admin_support_reply)));
        return new DemoChat(
                context.getString(R.string.chat_support_title),
                context.getString(R.string.chat_dialog_support_subtitle),
                context.getString(R.string.chat_support_subtitle),
                context.getString(R.string.chat_support_time),
                "S",
                R.drawable.bg_chat_avatar,
                1,
                messages);
    }

    static List<DemoChat> otherChats(Context context) {
        List<DemoChat> chats = new ArrayList<DemoChat>();

        List<DemoMessage> groupMessages = new ArrayList<DemoMessage>();
        groupMessages.add(in(context.getString(R.string.review_demo_1_author),
                context.getString(R.string.chat_group_hello)));
        groupMessages.add(in(context.getString(R.string.review_demo_2_author),
                context.getString(R.string.chat_group_reply)));
        groupMessages.add(system(context.getString(R.string.chat_group_join)));
        chats.add(new DemoChat(
                context.getString(R.string.chat_group_title),
                context.getString(R.string.chat_dialog_group_subtitle),
                context.getString(R.string.chat_group_subtitle),
                context.getString(R.string.chat_group_time),
                "S",
                R.drawable.bg_avatar_blue,
                2,
                groupMessages));

        List<DemoMessage> directMessages = new ArrayList<DemoMessage>();
        directMessages.add(out(context.getString(R.string.chat_roman_message_1)));
        directMessages.add(in(context.getString(R.string.chat_roman_title),
                context.getString(R.string.chat_roman_message_2)));
        chats.add(new DemoChat(
                context.getString(R.string.chat_roman_title),
                context.getString(R.string.chat_dialog_roman_subtitle),
                context.getString(R.string.chat_roman_subtitle),
                context.getString(R.string.chat_roman_time),
                "r",
                R.drawable.bg_avatar_green,
                0,
                directMessages));

        return chats;
    }
}
