package dao;

import jakarta.persistence.EntityManager;
import jakarta.persistence.EntityTransaction;
import jakarta.persistence.Query;
import utils.JpaUtils;
import utils.OnlineVisitTracker;

import java.sql.Date;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.Map;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * DAO lưu trữ và thống kê lượt truy cập link online từ bảng daily rollup LuotTruyCapOnline.
 */
public class OnlineVisitDao {

    private static final Logger LOGGER = Logger.getLogger(OnlineVisitDao.class.getName());

    private static final String UPSERT_SQL =
            "INSERT INTO LuotTruyCapOnline (NgayTruyCap, SoLuot, CapNhatLuc) " +
            "VALUES (?1, ?2, CURRENT_TIMESTAMP) " +
            "ON CONFLICT (NgayTruyCap) DO UPDATE SET " +
            "SoLuot = LuotTruyCapOnline.SoLuot + EXCLUDED.SoLuot, " +
            "CapNhatLuc = CURRENT_TIMESTAMP";

    private static final String STATS_SQL =
            "SELECT " +
            "COALESCE(SUM(CASE WHEN NgayTruyCap = ?1 THEN SoLuot ELSE 0 END), 0), " +
            "COALESCE(SUM(CASE WHEN NgayTruyCap >= ?2 AND NgayTruyCap < ?3 THEN SoLuot ELSE 0 END), 0), " +
            "COALESCE(SUM(SoLuot), 0) " +
            "FROM LuotTruyCapOnline";

    /**
     * DTO thống kê lượt truy cập online (Hôm nay, Tháng này, Tổng cộng).
     */
    public static final class VisitStats {
        private final long today;
        private final long thisMonth;
        private final long total;

        public VisitStats(long today, long thisMonth, long total) {
            this.today = today;
            this.thisMonth = thisMonth;
            this.total = total;
        }

        public long getToday() {
            return today;
        }

        public long getThisMonth() {
            return thisMonth;
        }

        public long getTotal() {
            return total;
        }
    }

    /**
     * Ghi dồn các delta lượt truy cập theo ngày xuống PostgreSQL bằng Atomic UPSERT trong 1 transaction.
     *
     * @return true nếu flush thành công hoặc không có dữ liệu cần flush; false nếu lỗi DB.
     */
    public boolean flushDeltas(Map<LocalDate, Long> deltas) {
        if (deltas == null || deltas.isEmpty()) {
            return true;
        }

        boolean hasPositive = false;
        for (Long val : deltas.values()) {
            if (val != null && val > 0L) {
                hasPositive = true;
                break;
            }
        }
        if (!hasPositive) {
            return true;
        }

        EntityManager em = JpaUtils.getEntityManager();
        EntityTransaction tx = em.getTransaction();
        try {
            tx.begin();
            Query upsertQuery = em.createNativeQuery(UPSERT_SQL);
            for (Map.Entry<LocalDate, Long> entry : deltas.entrySet()) {
                LocalDate date = entry.getKey();
                Long count = entry.getValue();
                if (date == null || count == null || count <= 0L) {
                    continue;
                }
                upsertQuery.setParameter(1, Date.valueOf(date));
                upsertQuery.setParameter(2, count);
                upsertQuery.executeUpdate();
            }
            tx.commit();
            return true;
        } catch (Exception e) {
            if (tx != null && tx.isActive()) {
                tx.rollback();
            }
            LOGGER.log(Level.WARNING, "Không thể flush delta lượt truy cập online xuống CSDL.", e);
            return false;
        } finally {
            em.close();
        }
    }

    /**
     * Lấy thống kê lượt truy cập online thời gian thực (tổng đã lưu DB + phần pending trong RAM).
     */
    public VisitStats getVisitStats() {
        LocalDate today = LocalDate.now();
        YearMonth currentMonth = YearMonth.from(today);
        LocalDate monthStart = currentMonth.atDay(1);
        LocalDate nextMonthStart = currentMonth.plusMonths(1).atDay(1);

        long dbToday = 0L;
        long dbMonth = 0L;
        long dbTotal = 0L;

        EntityManager em = null;
        try {
            em = JpaUtils.getEntityManager();
            Query query = em.createNativeQuery(STATS_SQL);
            query.setParameter(1, Date.valueOf(today));
            query.setParameter(2, Date.valueOf(monthStart));
            query.setParameter(3, Date.valueOf(nextMonthStart));
            Object result = query.getSingleResult();
            if (result instanceof Object[] row && row.length >= 3) {
                dbToday = row[0] != null ? ((Number) row[0]).longValue() : 0L;
                dbMonth = row[1] != null ? ((Number) row[1]).longValue() : 0L;
                dbTotal = row[2] != null ? ((Number) row[2]).longValue() : 0L;
            }
        } catch (Exception e) {
            LOGGER.log(Level.WARNING, "Không thể truy vấn LuotTruyCapOnline, tạm trả số liệu pending trong RAM.", e);
        } finally {
            if (em != null && em.isOpen()) {
                em.close();
            }
        }

        long todayTotal = dbToday + OnlineVisitTracker.getPendingToday();
        long monthTotal = dbMonth + OnlineVisitTracker.getPendingMonth(currentMonth);
        long grandTotal = dbTotal + OnlineVisitTracker.getPendingTotal();

        return new VisitStats(todayTotal, monthTotal, grandTotal);
    }
}
