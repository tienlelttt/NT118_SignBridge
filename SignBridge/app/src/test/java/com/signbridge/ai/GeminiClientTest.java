package com.signbridge.ai;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;

import java.util.Arrays;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;

import okhttp3.mockwebserver.MockResponse;
import okhttp3.mockwebserver.MockWebServer;
import okhttp3.mockwebserver.SocketPolicy;

/** Phần tự chuyển mô hình dự phòng — đoạn giữ AI chạy được khi Gemini quá tải (503) hoặc gỡ mô hình (404). */
public class GeminiClientTest {
    private static final String OK_BODY = "{\"candidates\":[{\"content\":{\"parts\":["
            + "{\"text\":\"(suy nghĩ)\",\"thought\":true},{\"text\":\"Xin chào\"}]}}]}";

    private MockWebServer server;
    private GeminiClient client;
    private final List<String> events = new CopyOnWriteArrayList<>();
    private final CountDownLatch done = new CountDownLatch(1);

    @Before
    public void setUp() throws Exception {
        server = new MockWebServer();
        server.start();
        client = new GeminiClient(null, Runnable::run, server.url("/models/").toString() + "%s:generateContent");
    }

    @After
    public void tearDown() throws Exception {
        server.shutdown();
    }

    private void call() throws Exception {
        call(5);
    }

    private void call(int waitSeconds) throws Exception {
        client.send("test-key", "{}", Arrays.asList("model-a", "model-b"), 0, text -> text,
                new GeminiClient.ResultCallback<String>() {
                    @Override public void onResult(String r) { events.add("ok:" + r); done.countDown(); }
                    @Override public void onError(String m) { events.add("err:" + m); done.countDown(); }
                });
        assertTrue("không có callback", done.await(waitSeconds, TimeUnit.SECONDS));
        Thread.sleep(200); // nếu có callback thứ hai (lỗi quên return) thì nó đã kịp tới
    }

    @Test
    public void overloadedModelFallsBackToNextOnceAndSkipsThoughts() throws Exception {
        server.enqueue(new MockResponse().setResponseCode(503).setBody("{\"error\":{\"message\":\"busy\"}}"));
        server.enqueue(new MockResponse().setBody(OK_BODY));
        call();
        assertEquals(Arrays.asList("ok:Xin chào"), events);
        assertTrue(server.takeRequest().getPath().contains("/model-a:"));
        assertEquals("test-key", server.takeRequest().getHeader("x-goog-api-key"));
    }

    @Test
    public void cloudErrorNeverShowsBareErrorCode() {
        assertEquals("Chưa kết nối được máy chủ AI", GeminiClient.cloudError("NOT_FOUND", "NOT_FOUND"));
        assertEquals("Chưa kết nối được máy chủ AI", GeminiClient.cloudError(null, "Unable to resolve host"));
        assertEquals("Bạn gửi quá nhanh", GeminiClient.cloudError("RESOURCE_EXHAUSTED", "Bạn gửi quá nhanh"));
    }

    @Test
    public void lastModelErrorIsReportedOnce() throws Exception {
        server.enqueue(new MockResponse().setResponseCode(503));
        server.enqueue(new MockResponse().setResponseCode(503).setBody("{\"error\":{\"message\":\"busy\"}}"));
        call();
        assertEquals(Arrays.asList("err:Lỗi AI (HTTP 503): busy"), events);
        assertEquals(2, server.getRequestCount());
    }

    @Test
    public void silentServerFailsWithinCallTimeoutWithoutTryingNextModel() throws Exception {
        server.enqueue(new MockResponse().setSocketPolicy(SocketPolicy.NO_RESPONSE)); // mạng "treo": không trả lời
        server.enqueue(new MockResponse().setBody(OK_BODY));
        long t0 = System.nanoTime();
        call(15);
        long seconds = TimeUnit.NANOSECONDS.toSeconds(System.nanoTime() - t0);
        assertEquals(Arrays.asList("err:Không kết nối được máy chủ AI"), events);
        assertTrue("phải bỏ cuộc sau ~10 giây, mất " + seconds, seconds <= 11);
        assertEquals("lỗi mạng không được thử mô hình khác", 1, server.getRequestCount());
    }

    @Test
    public void badKeyIsNotRetried() throws Exception {
        server.enqueue(new MockResponse().setResponseCode(400).setBody("{\"error\":{\"message\":\"API key not valid\"}}"));
        call();
        assertEquals(Arrays.asList("err:Lỗi AI (HTTP 400): API key not valid"), events);
        assertEquals(1, server.getRequestCount());
    }
}
