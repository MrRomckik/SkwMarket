package com.skwayzi.skwmarket.core.protocol;

import com.skwayzi.skwmarket.core.TestFixtures;
import com.skwayzi.skwmarket.core.json.Json;
import org.junit.Test;

import java.util.Map;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.fail;

public class ProtocolTest {

    @Test
    public void deviceSnapshotFromProfileAndBack() {
        DeviceSnapshot snapshot = DeviceSnapshot.fromProfile(TestFixtures.device(10).build());
        assertEquals("HTC", snapshot.getManufacturer());
        assertEquals("Desire", snapshot.getModel());
        assertEquals(10, snapshot.getSdkInt());
        assertEquals("2.3.3", snapshot.getAndroidRelease());
        assertEquals("armeabi-v7a", snapshot.getAbi());

        Map<String, Object> parsed = Json.parseObject(snapshot.toJson());
        assertEquals(snapshot, DeviceSnapshot.fromJsonObject(parsed));
    }

    @Test
    public void userPublicRoundTrip() {
        UserPublic admin = new UserPublic(7L, "boss", Rank.PERMANENT, StaffRole.ADMIN, true, 1790000000L);
        UserPublic parsed = UserPublic.fromJsonObject(Json.parseObject(admin.toJson()));
        assertEquals(7L, parsed.getId());
        assertEquals("boss", parsed.getNick());
        assertEquals(Rank.PERMANENT, parsed.getRank());
        assertEquals(StaffRole.ADMIN, parsed.getStaffRole());
        assertEquals(true, parsed.isSponsor());
        assertEquals(1790000000L, parsed.getRegisteredAt());

        UserPublic plain = new UserPublic(8L, "newbie", Rank.NEWBIE, null, false, 0L);
        String json = plain.toJson();
        UserPublic parsedPlain = UserPublic.fromJsonObject(Json.parseObject(json));
        assertNull(parsedPlain.getStaffRole());
        assertEquals(Rank.NEWBIE, parsedPlain.getRank());
    }

    @Test
    public void reviewRoundTripKeepsDeviceInfo() {
        UserPublic author = new UserPublic(7L, "roman", Rank.MEMBER, null, false, 1790000000L);
        DeviceSnapshot device = new DeviceSnapshot("HTC", "Desire", 10, "2.3.3", "armeabi-v7a");
        Review review = Review.builder()
                .id(42L)
                .appPackage("org.example.app")
                .versionCode(12)
                .author(author)
                .rating(4)
                .works(WorksResult.STARTED)
                .text("Работает, но тормозит")
                .device(device)
                .createdAt(1790000100L)
                .updatedAt(1790000200L)
                .build();

        Review parsed = Review.fromJsonObject(Json.parseObject(review.toJson()));
        assertEquals(42L, parsed.getId());
        assertEquals("org.example.app", parsed.getAppPackage());
        assertEquals(12, parsed.getVersionCode());
        assertEquals(author.getNick(), parsed.getAuthor().getNick());
        assertEquals(4, parsed.getRating());
        assertEquals(WorksResult.STARTED, parsed.getWorks());
        assertEquals("Работает, но тормозит", parsed.getText());
        assertEquals(device, parsed.getDevice());
        assertEquals(1790000100L, parsed.getCreatedAt());
        assertEquals(1790000200L, parsed.getUpdatedAt());
    }

    @Test
    public void reviewWithoutTextOrRatingOnlyCompatMark() {
        Review review = Review.builder()
                .id(1L).appPackage("a.b").versionCode(1)
                .works(WorksResult.CRASHES)
                .device(new DeviceSnapshot("Samsung", "GT-I9000", 10, "2.3.6", "armeabi-v7a"))
                .createdAt(5L)
                .build();
        Review parsed = Review.fromJsonObject(Json.parseObject(review.toJson()));
        assertEquals(WorksResult.CRASHES, parsed.getWorks());
        assertEquals(0, parsed.getRating());
        assertEquals("", parsed.getText());
        assertNull(parsed.getAuthor());
    }

    @Test
    public void reviewValidation() {
        DeviceSnapshot device = new DeviceSnapshot("A", "B", 10, "2.3.3", "armeabi");
        try {
            Review.builder().appPackage("a.b").versionCode(1).rating(0).device(device).build();
            fail("Expected IllegalArgumentException");
        } catch (IllegalArgumentException expected) {
            // ok
        }
        try {
            Review.builder().appPackage("a.b").versionCode(1).rating(6).works(WorksResult.STARTED)
                    .device(device).build();
            fail("Expected IllegalArgumentException");
        } catch (IllegalArgumentException expected) {
            // ok
        }
        try {
            Review.builder().appPackage("a.b").versionCode(1).rating(5).build();
            fail("Expected IllegalArgumentException");
        } catch (IllegalArgumentException expected) {
            // ok
        }
    }

    @Test
    public void messageAndChatRoundTrip() {
        Message message = Message.builder()
                .id(100L).chatId(5L).authorId(Long.valueOf(7L)).authorType(Message.AuthorType.USER)
                .authorNick("roman").text("Привет").createdAt(1790000300L).clientMsgId("c-1")
                .build();
        Message parsed = Message.fromJsonObject(Json.parseObject(message.toJson()));
        assertEquals(100L, parsed.getId());
        assertEquals(5L, parsed.getChatId());
        assertEquals(Long.valueOf(7L), parsed.getAuthorId());
        assertEquals(Message.AuthorType.USER, parsed.getAuthorType());
        assertEquals("Привет", parsed.getText());
        assertEquals("c-1", parsed.getClientMsgId());

        Message support = Message.builder()
                .id(101L).chatId(5L).authorType(Message.AuthorType.TELEGRAM_ADMIN)
                .authorNick("admin").text("Помогу").createdAt(1790000400L).build();
        assertNull(support.getAuthorId());
        assertEquals(Message.AuthorType.TELEGRAM_ADMIN,
                Message.fromJsonObject(Json.parseObject(support.toJson())).getAuthorType());

        Chat chat = Chat.builder().id(5L).type(Chat.Type.SUPPORT).title(null)
                .unreadCount(2).lastMessage(message).build();
        Chat parsedChat = Chat.fromJsonObject(Json.parseObject(chat.toJson()));
        assertEquals(5L, parsedChat.getId());
        assertEquals(Chat.Type.SUPPORT, parsedChat.getType());
        assertEquals(2, parsedChat.getUnreadCount());
        assertEquals("Привет", parsedChat.getLastMessage().getText());
        assertNull(parsedChat.getTitle());
    }

    @Test
    public void messageValidationAndUnknownEnums() {
        try {
            Message.builder().id(1L).chatId(1L).authorType(Message.AuthorType.USER).text("x").build();
            fail("Expected IllegalArgumentException");
        } catch (IllegalArgumentException expected) {
            // ok
        }
        try {
            Message.builder().id(1L).chatId(1L).authorId(Long.valueOf(1L)).text("   ").build();
            fail("Expected IllegalArgumentException");
        } catch (IllegalArgumentException expected) {
            // ok
        }
        try {
            Rank.fromWire("king");
            fail("Expected IllegalArgumentException");
        } catch (IllegalArgumentException expected) {
            // ok
        }
        try {
            Chat.Type.fromWire("channel");
            fail("Expected IllegalArgumentException");
        } catch (IllegalArgumentException expected) {
            // ok
        }
    }
}
