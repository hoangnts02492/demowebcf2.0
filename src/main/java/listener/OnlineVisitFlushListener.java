package listener;

import dao.OnlineVisitDao;
import jakarta.servlet.ServletContextEvent;
import jakarta.servlet.ServletContextListener;
import jakarta.servlet.annotation.WebListener;
import utils.OnlineVisitTracker;

import java.time.LocalDate;
import java.util.Map;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Listener nền định kỳ mỗi 10 giây đẩy (flush) delta lượt truy cập online từ RAM xuống PostgreSQL.
 */
@WebListener
public class OnlineVisitFlushListener implements ServletContextListener {

    private static final Logger LOGGER = Logger.getLogger(OnlineVisitFlushListener.class.getName());

    private ScheduledExecutorService scheduler;
    private OnlineVisitDao onlineVisitDao;

    @Override
    public void contextInitialized(ServletContextEvent sce) {
        onlineVisitDao = new OnlineVisitDao();
        scheduler = Executors.newSingleThreadScheduledExecutor(r -> {
            Thread t = new Thread(r, "online-visit-flush");
            t.setDaemon(true);
            return t;
        });

        scheduler.scheduleAtFixedRate(() -> {
            try {
                flush();
            } catch (Exception ex) {
                LOGGER.log(Level.WARNING, "Lỗi trong tác vụ định kỳ flush lượt truy cập online.", ex);
            }
        }, 10, 10, TimeUnit.SECONDS);

        LOGGER.info("[OnlineVisitFlushListener] Đã khởi tạo bộ flush lượt truy cập online (chu kỳ 10 giây).");
    }

    @Override
    public void contextDestroyed(ServletContextEvent sce) {
        if (scheduler != null && !scheduler.isShutdown()) {
            scheduler.shutdown();
        }
        try {
            flush();
        } catch (Exception ex) {
            LOGGER.log(Level.WARNING, "Lỗi khi flush lượt truy cập online lần cuối lúc tắt ứng dụng.", ex);
        }
        if (scheduler != null && !scheduler.isTerminated()) {
            scheduler.shutdownNow();
        }
        LOGGER.info("[OnlineVisitFlushListener] Đã dừng bộ flush lượt truy cập online.");
    }

    private synchronized void flush() {
        if (onlineVisitDao == null) {
            return;
        }
        Map<LocalDate, Long> deltas = OnlineVisitTracker.drainDeltas();
        if (deltas.isEmpty()) {
            return;
        }
        boolean success = onlineVisitDao.flushDeltas(deltas);
        if (!success) {
            OnlineVisitTracker.restoreDeltas(deltas);
        }
    }
}
