package utils;

import java.time.LocalDate;
import java.time.YearMonth;
import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.LongAdder;

/**
 * Bộ đếm lượt truy cập link online (không qua QR bàn) trong bộ nhớ hiệu năng cao.
 * Sử dụng ConcurrentHashMap + LongAdder để không lock trên hot-path recordVisit
 * và sumThenReset() để rút delta nguyên tử khi flush xuống DB định kỳ.
 */
public final class OnlineVisitTracker {

    public static final int MAX_BUCKETS = 60;

    private static final TrackerBuffer INSTANCE = new TrackerBuffer();

    private OnlineVisitTracker() {
    }

    /**
     * Tạo một TrackerBuffer cô lập phục vụ kiểm thử tải/đơn vị trong RAM mà không chạm singleton thật.
     */
    public static TrackerBuffer newIsolatedTracker() {
        return new TrackerBuffer();
    }

    public static void recordVisit(LocalDate date) {
        INSTANCE.recordVisit(date);
    }

    public static Map<LocalDate, Long> drainDeltas() {
        return INSTANCE.drainDeltas();
    }

    public static void restoreDeltas(Map<LocalDate, Long> deltas) {
        INSTANCE.restoreDeltas(deltas);
    }

    public static long getPendingToday() {
        return INSTANCE.getPendingToday();
    }

    public static long getPendingMonth(YearMonth month) {
        return INSTANCE.getPendingMonth(month);
    }

    public static long getPendingTotal() {
        return INSTANCE.getPendingTotal();
    }

    /**
     * Bộ đệm đếm theo ngày (có thể khởi tạo tách biệt cho test hoặc dùng qua singleton).
     */
    public static final class TrackerBuffer {
        private final ConcurrentHashMap<LocalDate, LongAdder> buckets = new ConcurrentHashMap<>();
        private final Object lifecycleLock = new Object();

        public void recordVisit(LocalDate date) {
            LocalDate targetDate = (date != null) ? date : LocalDate.now();
            LongAdder adder = getOrCreateBucket(targetDate);
            if (adder != null) {
                adder.increment();
            }
        }

        public Map<LocalDate, Long> drainDeltas() {
            Map<LocalDate, Long> drained = new HashMap<>();
            for (Map.Entry<LocalDate, LongAdder> entry : buckets.entrySet()) {
                long delta = entry.getValue().sumThenReset();
                if (delta > 0L) {
                    drained.put(entry.getKey(), delta);
                }
            }
            return drained;
        }

        public void restoreDeltas(Map<LocalDate, Long> deltas) {
            if (deltas == null || deltas.isEmpty()) {
                return;
            }
            for (Map.Entry<LocalDate, Long> entry : deltas.entrySet()) {
                LocalDate key = entry.getKey();
                Long value = entry.getValue();
                if (key == null || value == null || value <= 0L) {
                    continue;
                }
                LongAdder adder = getOrCreateBucket(key);
                if (adder != null) {
                    adder.add(value);
                }
            }
        }

        public long getPendingToday() {
            LongAdder adder = buckets.get(LocalDate.now());
            return adder != null ? adder.sum() : 0L;
        }

        public long getPendingMonth(YearMonth month) {
            if (month == null) {
                return 0L;
            }
            long sum = 0L;
            for (Map.Entry<LocalDate, LongAdder> entry : buckets.entrySet()) {
                if (YearMonth.from(entry.getKey()).equals(month)) {
                    sum += entry.getValue().sum();
                }
            }
            return sum;
        }

        public long getPendingTotal() {
            long sum = 0L;
            for (LongAdder adder : buckets.values()) {
                sum += adder.sum();
            }
            return sum;
        }

        private LongAdder getOrCreateBucket(LocalDate date) {
            LongAdder existing = buckets.get(date);
            if (existing != null) {
                return existing;
            }
            synchronized (lifecycleLock) {
                existing = buckets.get(date);
                if (existing != null) {
                    return existing;
                }
                if (buckets.size() >= MAX_BUCKETS) {
                    LocalDate oldest = findOldestBucketKey();
                    if (oldest != null) {
                        if (date.isBefore(oldest)) {
                            // Ngày quá cũ so với cửa sổ 60 ngày gần nhất -> bỏ qua để tránh đẩy bucket mới
                            return null;
                        }
                        buckets.remove(oldest);
                    }
                }
                LongAdder created = new LongAdder();
                buckets.put(date, created);
                return created;
            }
        }

        private LocalDate findOldestBucketKey() {
            LocalDate oldest = null;
            for (LocalDate key : buckets.keySet()) {
                if (oldest == null || key.isBefore(oldest)) {
                    oldest = key;
                }
            }
            return oldest;
        }
    }
}
