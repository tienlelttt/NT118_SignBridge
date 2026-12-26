package com.signbridge;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.fail;
import static org.junit.Assert.assertTrue;

import android.content.Context;
import android.content.SharedPreferences;

import androidx.test.ext.junit.runners.AndroidJUnit4;
import androidx.test.platform.app.InstrumentationRegistry;

import com.google.android.gms.tasks.Tasks;
import com.google.firebase.auth.EmailAuthProvider;
import com.google.firebase.firestore.DocumentReference;
import com.google.firebase.firestore.FirebaseFirestore;
import com.signbridge.data.Account;
import com.signbridge.data.Cloud;
import com.signbridge.data.ConversationSave;
import com.signbridge.data.DbHelper;
import com.signbridge.data.Models.Conversation;
import com.signbridge.data.Models.Message;
import com.signbridge.data.UserRepository;

import com.signbridge.ui.history.EmergencyActivity;

import org.junit.Assume;
import org.junit.Test;
import org.junit.runner.RunWith;

import java.time.LocalDate;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;

/**
 * Tầng dữ liệu tài khoản chạy với Firebase Emulator (firebase/firestore.rules thật): đăng ký → lưu hội thoại →
 * đọc lịch sử → cộng điểm, ôn tập Leitner → đọc tiến độ/streak → đăng xuất. Bỏ qua nếu bản build không dùng emulator.
 */
@RunWith(AndroidJUnit4.class)
public class AccountDataFlowTest {
    @Test
    public void signUpSaveHistoryAndProgressPassRules() throws Exception {
        Context c = InstrumentationRegistry.getInstrumentation().getTargetContext();
        Cloud.init(c);
        Assume.assumeTrue("cần Firebase Emulator (bản debug không có google-services.json)", Cloud.isEmulator());
        Account.signOut();
        String email = "test" + System.currentTimeMillis() + "@example.com";
        Tasks.await(Account.signUp("Người thử", email, "matkhau123"), 30, TimeUnit.SECONDS);
        assertTrue(Account.isSignedIn());

        UserRepository repo = UserRepository.get();
        String id = Tasks.await(repo.saveConversation("Khám bệnh", Arrays.asList(
                new Message(false, "Uống thuốc sau khi ăn"), new Message(true, "Cảm ơn bác sĩ"))));
        List<Conversation> list = Tasks.await(repo.listConversations(), 30, TimeUnit.SECONDS);
        assertEquals(1, list.size());
        assertEquals(id, list.get(0).id);
        assertEquals(2, list.get(0).messageCount);
        Conversation full = Tasks.await(repo.getConversation(id), 30, TimeUnit.SECONDS);
        assertEquals("Uống thuốc sau khi ăn", full.messages.get(0).text);

        repo.setGoal(5);
        repo.addPoints(3, 5);
        repo.addPoints(3, 5);
        repo.recordReview("bác sĩ", null, true, 80);
        repo.incrementCounter("practicePasses");
        UserRepository.Progress p = null;
        for (int i = 0; i < 10; i++) { // ghi offline-first: đợi máy chủ xác nhận rồi đọc lại
            Thread.sleep(1000);
            p = Tasks.await(repo.loadProgress(), 30, TimeUnit.SECONDS);
            if (p.todayPoints(LocalDate.now()) >= 6 && !p.signs.isEmpty()) break;
        }
        assertEquals(5, p.goal);
        assertEquals(6, p.todayPoints(LocalDate.now()));
        assertTrue("đạt mục tiêu hôm nay", p.streak(LocalDate.now()).metToday);
        assertEquals(1, p.streak(LocalDate.now()).current);
        assertEquals(2, p.signs.get(UserRepository.docId("bác sĩ")).box);
        assertEquals(80, p.signs.get(UserRepository.docId("bác sĩ")).best);
        assertEquals(1, p.practicePasses);

        String uid = Account.uid();
        FirebaseFirestore firestore = FirebaseFirestore.getInstance();
        checkCardSync(c, uid, firestore);
        DbHelper draftDb = DbHelper.get(c);
        Message older = new Message(true, "Câu của lần mở trước, chưa lưu");
        draftDb.addDraft(older);
        Message original = new Message(false, "Chờ máy chủ xác nhận");
        draftDb.addDraft(original);
        Tasks.await(firestore.disableNetwork(), 15, TimeUnit.SECONDS);
        try {
            ConversationSave.start(c, uid, "Lưu khi mất mạng", Collections.singletonList(original));
            assertEquals("Chờ máy chủ xác nhận", ConversationSave.pending(c, uid).messages().get(0).text);
            assertTrue(draftDb.getDraft().stream().anyMatch(message -> message.id == original.id));
        } finally {
            Tasks.await(firestore.enableNetwork(), 15, TimeUnit.SECONDS);
        }
        Message newer = new Message(true, "Câu mới sau lần lưu");
        draftDb.addDraft(newer);
        for (int i = 0; i < 45 && ConversationSave.pending(c, uid) != null; i++) Thread.sleep(1000);
        assertNull("Bản nháp đã được máy chủ xác nhận", ConversationSave.pending(c, uid));
        assertFalse(draftDb.getDraft().stream().anyMatch(message -> message.id == original.id));
        assertTrue(draftDb.getDraft().stream().anyMatch(message -> message.id == newer.id));
        assertTrue("Nháp cũ chưa lưu không được mất", draftDb.getDraft().stream().anyMatch(message -> message.id == older.id));
        assertEquals(2, Tasks.await(repo.listConversations(), 30, TimeUnit.SECONDS).size());

        // Xác thực sai không được ghi trạng thái xóa hoặc xóa bất kỳ dữ liệu nào.
        try {
            Tasks.await(Account.deleteAccount(EmailAuthProvider.getCredential(email, "saiMatKhau123")),
                    30, TimeUnit.SECONDS);
            fail("Xóa tài khoản khi xác thực lại sai mật khẩu");
        } catch (ExecutionException expected) {
            assertFalse(Account.isDeletionPending(c, uid));
            assertNotNull(Tasks.await(repo.getConversation(id), 30, TimeUnit.SECONDS));
        }

        // Mô phỏng lần xóa trước đã khóa ghi và xóa một hội thoại rồi bị gián đoạn.
        DocumentReference profile = firestore.collection("users").document(uid);
        Tasks.await(firestore.collection("accountDeletions").document(uid)
                .set(Collections.singletonMap("requested", true)), 30, TimeUnit.SECONDS);
        Tasks.await(profile.collection("conversations").document(id).delete(), 30, TimeUnit.SECONDS);
        Tasks.await(Account.deleteAccount(EmailAuthProvider.getCredential(email, "matkhau123")), 60, TimeUnit.SECONDS);
        assertFalse(Account.isSignedIn());
        assertTrue("thẻ trên máy bị xóa theo tài khoản", cardPrefs(c, uid).getAll().isEmpty());
        try {
            Tasks.await(Account.signIn(email, "matkhau123"), 30, TimeUnit.SECONDS);
            throw new AssertionError("tài khoản đã xóa vẫn đăng nhập được");
        } catch (java.util.concurrent.ExecutionException expected) {
            // đúng: tài khoản không còn
        }
    }

    /** Lưu khi mất mạng → có mạng thì lên máy chủ; máy mới (bản trên máy trống) tải lại được. */
    private static void checkCardSync(Context c, String uid, FirebaseFirestore firestore) throws Exception {
        SharedPreferences card = cardPrefs(c, uid);
        UserRepository repo = UserRepository.get();
        Tasks.await(EmergencyActivity.sync(c), 30, TimeUnit.SECONDS); // máy chủ chưa có thẻ: không lỗi, không đổi gì
        card.edit().putString("em_name", "An").commit();
        Tasks.await(EmergencyActivity.sync(c), 30, TimeUnit.SECONDS);
        assertNull("thẻ của bản cũ không tự đẩy lên", Tasks.await(repo.loadCard(), 30, TimeUnit.SECONDS));

        card.edit().putBoolean("pending_sync", true).commit(); // như bấm Lưu
        Tasks.await(firestore.disableNetwork(), 15, TimeUnit.SECONDS);
        com.google.android.gms.tasks.Task<Void> push = EmergencyActivity.sync(c);
        Thread.sleep(500);
        assertTrue("mất mạng thì vẫn còn chờ", card.contains("pending_sync"));
        Tasks.await(firestore.enableNetwork(), 15, TimeUnit.SECONDS);
        Tasks.await(push, 30, TimeUnit.SECONDS);
        assertEquals("An", Tasks.await(repo.loadCard(), 30, TimeUnit.SECONDS).get("em_name"));
        for (int i = 0; i < 20 && card.contains("pending_sync"); i++) Thread.sleep(100);
        assertFalse(card.contains("pending_sync"));

        card.edit().clear().commit(); // máy mới
        Tasks.await(EmergencyActivity.sync(c), 30, TimeUnit.SECONDS);
        assertEquals("An", card.getString("em_name", ""));
    }

    private static SharedPreferences cardPrefs(Context c, String uid) {
        return c.getSharedPreferences(Account.CARD_PREFS + uid, Context.MODE_PRIVATE);
    }
}
