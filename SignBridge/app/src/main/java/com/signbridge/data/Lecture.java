package com.signbridge.data;

import androidx.annotation.Nullable;

import com.google.android.gms.tasks.Task;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.QuerySnapshot;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** Bài giảng video do quản trị viên đăng trên website (firebase/admin). Ai cũng đọc được bản đã đăng. */
public final class Lecture {
    public final String title, description, lessonId, videoUrl;
    private final long createdAt;

    private Lecture(String title, String description, String lessonId, String videoUrl, long createdAt) {
        this.title = title;
        this.description = description;
        this.lessonId = lessonId;
        this.videoUrl = videoUrl;
        this.createdAt = createdAt;
    }

    /** @return null nếu thiếu tiêu đề hoặc link không phải https (không mở link lạ). */
    @Nullable
    static Lecture of(@Nullable String title, @Nullable String description, @Nullable String lessonId,
                      @Nullable String videoUrl, @Nullable Long createdAt) {
        if (title == null || title.isEmpty() || videoUrl == null || !videoUrl.startsWith("https://")) return null;
        return new Lecture(title, description != null ? description : "", lessonId != null ? lessonId : "",
                videoUrl, createdAt != null ? createdAt : 0);
    }

    /** File .mp4 phát được ngay trong app; link khác (YouTube...) mở bằng ứng dụng bên ngoài. */
    public boolean isVideoFile() {
        return videoUrl.split("[?#]", 2)[0].toLowerCase(Locale.ROOT).endsWith(".mp4");
    }

    /** Các bài đã đăng, mới nhất trước. Mất mạng mà chưa có bản đệm thì task thất bại. */
    public static Task<List<Lecture>> published() {
        return FirebaseFirestore.getInstance().collection("lectures").whereEqualTo("published", true).get()
                .continueWith(task -> {
                    QuerySnapshot result = task.getResult();
                    if (result.isEmpty() && result.getMetadata().isFromCache()) throw new IOException("offline");
                    List<Lecture> out = new ArrayList<>();
                    for (DocumentSnapshot d : result.getDocuments()) {
                        Lecture l = of(d.getString("title"), d.getString("description"), d.getString("lessonId"),
                                d.getString("videoUrl"), d.getLong("createdAt"));
                        if (l != null) out.add(l);
                    }
                    out.sort((a, b) -> Long.compare(b.createdAt, a.createdAt));
                    return out;
                });
    }
}
