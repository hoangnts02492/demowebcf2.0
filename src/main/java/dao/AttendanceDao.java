package dao;

import entity.Attendance;
import entity.User;
import jakarta.persistence.EntityManager;
import jakarta.persistence.EntityTransaction;
import jakarta.persistence.TemporalType;
import jakarta.persistence.TypedQuery;
import utils.JpaUtils;

import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.Calendar;
import java.util.Collections;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Lớp DAO quản lý cơ sở dữ liệu cho bảng ChamCong (Chấm công nhân viên).
 */
public class AttendanceDao {

    private static final Logger LOGGER = Logger.getLogger(AttendanceDao.class.getName());
    private static final int MAX_NOTE_LENGTH = 255;
    private static final DateTimeFormatter TIME_FORMATTER = DateTimeFormatter.ofPattern("HH:mm");

    public static final String SHIFT_MORNING = "Ca Sáng (07:00 - 13:00)";
    public static final String SHIFT_AFTERNOON = "Ca Chiều (14:00 - 19:00)";
    public static final String SHIFT_EVENING = "Ca Tối (19:30 - 22:30)";
    public static final String SHIFT_FLEXIBLE_PREFIX = "Ca Linh Hoạt";

    private static final ShiftWindow WINDOW_MORNING = new ShiftWindow(SHIFT_MORNING, "SANG", 6, 45, 7, 0, 13, 0);
    private static final ShiftWindow WINDOW_AFTERNOON = new ShiftWindow(SHIFT_AFTERNOON, "CHIEU", 13, 45, 14, 0, 19, 0);
    private static final ShiftWindow WINDOW_EVENING = new ShiftWindow(SHIFT_EVENING, "TOI", 19, 15, 19, 30, 22, 30);

    public static final class ShiftWindow {
        private final String shiftName;
        private final String slotKey;
        private final int openHour;
        private final int openMinute;
        private final int startHour;
        private final int startMinute;
        private final int endHour;
        private final int endMinute;

        public ShiftWindow(String shiftName, String slotKey, int openHour, int openMinute,
                           int startHour, int startMinute, int endHour, int endMinute) {
            this.shiftName = shiftName;
            this.slotKey = slotKey;
            this.openHour = openHour;
            this.openMinute = openMinute;
            this.startHour = startHour;
            this.startMinute = startMinute;
            this.endHour = endHour;
            this.endMinute = endMinute;
        }

        public String getShiftName() { return shiftName; }
        public String getSlotKey() { return slotKey; }
        public int getOpenHour() { return openHour; }
        public int getOpenMinute() { return openMinute; }
        public int getStartHour() { return startHour; }
        public int getStartMinute() { return startMinute; }
        public int getEndHour() { return endHour; }
        public int getEndMinute() { return endMinute; }

        public String getDisplayTime() {
            return String.format("%02d:%02d - %02d:%02d", startHour, startMinute, endHour, endMinute);
        }
    }

    public static ShiftWindow resolveShiftWindow(Date now) {
        if (now == null) {
            now = new Date();
        }
        Calendar cal = Calendar.getInstance();
        cal.setTime(now);
        int m = cal.get(Calendar.HOUR_OF_DAY) * 60 + cal.get(Calendar.MINUTE);

        if (6 * 60 + 45 <= m && m < 13 * 60) {
            return WINDOW_MORNING;
        }
        if (13 * 60 + 45 <= m && m < 19 * 60) {
            return WINDOW_AFTERNOON;
        }
        if (19 * 60 + 15 <= m && m < 22 * 60 + 30) {
            return WINDOW_EVENING;
        }
        return null;
    }

    public static String getNextShiftHint(Date now) {
        if (now == null) {
            now = new Date();
        }
        Calendar cal = Calendar.getInstance();
        cal.setTime(now);
        int m = cal.get(Calendar.HOUR_OF_DAY) * 60 + cal.get(Calendar.MINUTE);

        if (m < 6 * 60 + 45) {
            return "Hiện ngoài khung giờ làm việc. Ca tiếp theo: Ca Sáng từ 07:00 (mở điểm danh từ 06:45).";
        }
        if (m < 13 * 60) {
            return "Ca tiếp theo: Ca Chiều từ 14:00 (mở điểm danh từ 13:45).";
        }
        if (m < 13 * 60 + 45) {
            return "Hiện ngoài khung giờ ca làm việc. Ca tiếp theo: Ca Chiều từ 14:00 (mở điểm danh từ 13:45).";
        }
        if (m < 19 * 60) {
            return "Ca tiếp theo: Ca Tối từ 19:30 (mở điểm danh từ 19:15).";
        }
        if (m < 19 * 60 + 15) {
            return "Hiện ngoài khung giờ ca làm việc. Ca tiếp theo: Ca Tối từ 19:30 (mở điểm danh từ 19:15).";
        }
        if (m < 22 * 60 + 30) {
            return "Ca tiếp theo: Ca Sáng ngày mai từ 07:00 (mở điểm danh từ 06:45).";
        }
        return "Hiện ngoài khung giờ làm việc. Hệ thống sẽ mở lại vào Ca Sáng ngày mai từ 07:00 (mở điểm danh từ 06:45).";
    }

    public static boolean isFlexibleShift(String tenCa) {
        if (tenCa == null) {
            return false;
        }
        String lower = tenCa.toLowerCase(Locale.ROOT);
        return lower.contains("linh hoạt") || lower.contains("linh hoat");
    }

    public static boolean isAllowedFixedShift(String tenCa) {
        if (tenCa == null) {
            return false;
        }
        String trimmed = tenCa.trim();
        return SHIFT_MORNING.equals(trimmed)
                || SHIFT_AFTERNOON.equals(trimmed)
                || SHIFT_EVENING.equals(trimmed);
    }

    public static ShiftWindow resolveShiftWindowByName(String tenCa) {
        if (tenCa == null || tenCa.trim().isEmpty()) {
            return null;
        }
        String lower = tenCa.toLowerCase(Locale.ROOT);
        if (lower.contains("chiều") || lower.contains("chieu") || lower.contains("14:00")) {
            return WINDOW_AFTERNOON;
        }
        if (lower.contains("tối") || lower.contains("toi") || lower.contains("đêm") || lower.contains("dem") || lower.contains("19:30")) {
            return WINDOW_EVENING;
        }
        if (lower.contains("sáng") || lower.contains("sang") || lower.contains("07:00")) {
            return WINDOW_MORNING;
        }
        return null;
    }

    public static boolean matchesShiftSlot(String tenCa, ShiftWindow window) {
        if (window == null) {
            return false;
        }
        ShiftWindow byName = resolveShiftWindowByName(tenCa);
        return byName != null && window.getSlotKey().equals(byName.getSlotKey());
    }

    public static String buildFlexibleShiftName(ShiftWindow window) {
        if (window == null) {
            return SHIFT_FLEXIBLE_PREFIX;
        }
        return SHIFT_FLEXIBLE_PREFIX + " - " + window.getShiftName();
    }

    public static int[] resolveShiftEndHourMinute(String tenCa, Date gioVao) {
        ShiftWindow byName = resolveShiftWindowByName(tenCa);
        if (byName != null) {
            return new int[] { byName.getEndHour(), byName.getEndMinute() };
        }
        if (gioVao != null) {
            Calendar cal = Calendar.getInstance();
            cal.setTime(gioVao);
            int m = cal.get(Calendar.HOUR_OF_DAY) * 60 + cal.get(Calendar.MINUTE);
            if (m < 13 * 60) {
                return new int[] { WINDOW_MORNING.getEndHour(), WINDOW_MORNING.getEndMinute() };
            }
            if (m < 19 * 60) {
                return new int[] { WINDOW_AFTERNOON.getEndHour(), WINDOW_AFTERNOON.getEndMinute() };
            }
            if (m < 22 * 60 + 30) {
                return new int[] { WINDOW_EVENING.getEndHour(), WINDOW_EVENING.getEndMinute() };
            }
            return new int[] { cal.get(Calendar.HOUR_OF_DAY), cal.get(Calendar.MINUTE) };
        }
        return new int[] { WINDOW_MORNING.getEndHour(), WINDOW_MORNING.getEndMinute() };
    }

    private static String formatTime(Date date) {
        return LocalDateTime.ofInstant(Instant.ofEpochMilli(date.getTime()), ZoneId.systemDefault())
                .format(TIME_FORMATTER);
    }

    private static String escapeLike(String input) {
        return input.replace("\\", "\\\\")
                    .replace("%", "\\%")
                    .replace("_", "\\_");
    }

    private static String truncateNote(String note) {
        if (note == null || note.length() <= MAX_NOTE_LENGTH) {
            return note;
        }
        return note.substring(0, MAX_NOTE_LENGTH);
    }

    /**
     * Lấy toàn bộ danh sách chấm công (Sắp xếp mới nhất lên đầu).
     */
    public List<Attendance> findAll() {
        EntityManager em = JpaUtils.getEntityManager();
        try {
            String jpql = "SELECT a FROM Attendance a LEFT JOIN FETCH a.user u LEFT JOIN FETCH u.role ORDER BY a.ngayChamCong DESC, a.maChamCong DESC";
            TypedQuery<Attendance> query = em.createQuery(jpql, Attendance.class);
            return query.getResultList();
        } finally {
            em.close();
        }
    }

    /**
     * Tìm bản ghi chấm công theo ID.
     */
    public Attendance findById(int id) {
        EntityManager em = JpaUtils.getEntityManager();
        try {
            return em.find(Attendance.class, id);
        } finally {
            em.close();
        }
    }

    /**
     * Tìm danh sách chấm công theo một ngày cụ thể (YYYY-MM-DD).
     */
    public List<Attendance> findByDate(Date date) {
        if (date == null) {
            return Collections.emptyList();
        }
        EntityManager em = JpaUtils.getEntityManager();
        try {
            String jpql = "SELECT a FROM Attendance a LEFT JOIN FETCH a.user u LEFT JOIN FETCH u.role WHERE a.ngayChamCong = :date ORDER BY a.maChamCong DESC";
            TypedQuery<Attendance> query = em.createQuery(jpql, Attendance.class);
            query.setParameter("date", truncateToDate(date), TemporalType.DATE);
            return query.getResultList();
        } finally {
            em.close();
        }
    }

    /**
     * Lọc danh sách chấm công theo chuỗi ngày (YYYY-MM-DD) và tên/email nhân viên.
     */
    public List<Attendance> searchAttendance(Date dateFilter, String keyword) {
        EntityManager em = JpaUtils.getEntityManager();
        try {
            StringBuilder jpql = new StringBuilder("SELECT a FROM Attendance a LEFT JOIN FETCH a.user u LEFT JOIN FETCH u.role WHERE 1=1");
            if (dateFilter != null) {
                jpql.append(" AND a.ngayChamCong = :dateFilter");
            }
            if (keyword != null && !keyword.trim().isEmpty()) {
                jpql.append(" AND (LOWER(u.hoTen) LIKE :kw ESCAPE '\\' OR LOWER(u.email) LIKE :kw ESCAPE '\\' OR u.soDienThoai LIKE :kw ESCAPE '\\')");
            }
            jpql.append(" ORDER BY a.ngayChamCong DESC, a.maChamCong DESC");

            TypedQuery<Attendance> query = em.createQuery(jpql.toString(), Attendance.class);
            if (dateFilter != null) {
                query.setParameter("dateFilter", truncateToDate(dateFilter), TemporalType.DATE);
            }
            if (keyword != null && !keyword.trim().isEmpty()) {
                query.setParameter("kw", "%" + escapeLike(keyword.trim().toLowerCase()) + "%");
            }
            return query.getResultList();
        } finally {
            em.close();
        }
    }

    /**
     * Truy vấn toàn bộ bản ghi chấm công của 1 Nhân viên trong ngày cụ thể.
     */
    private List<Attendance> findRecordsByUserAndDateInternal(EntityManager em, int userId, Date date) {
        Date startOfDay = truncateToDate(date);
        Calendar cal = Calendar.getInstance();
        cal.setTime(startOfDay);
        cal.add(Calendar.DAY_OF_MONTH, 1);
        Date endOfDay = cal.getTime();

        String jpql = "SELECT a FROM Attendance a WHERE a.user.maNguoiDung = :userId AND a.ngayChamCong >= :startOfDay AND a.ngayChamCong < :endOfDay ORDER BY a.maChamCong DESC";
        TypedQuery<Attendance> query = em.createQuery(jpql, Attendance.class);
        query.setParameter("userId", userId);
        query.setParameter("startOfDay", startOfDay, TemporalType.DATE);
        query.setParameter("endOfDay", endOfDay, TemporalType.DATE);
        return query.getResultList();
    }

    /**
     * Tìm bản ghi chấm công theo Mã Nhân Viên và Ngày (So sánh dải ngày trong cùng 1 ngày).
     */
    public Attendance findByUserAndDate(int userId, Date date) {
        if (date == null) {
            return null;
        }
        EntityManager em = JpaUtils.getEntityManager();
        try {
            List<Attendance> list = findRecordsByUserAndDateInternal(em, userId, date);
            return list.isEmpty() ? null : list.get(0);
        } finally {
            em.close();
        }
    }

    /**
     * Tìm bản ghi Ca Linh Hoạt được Admin cấp sẵn hôm nay nhưng nhân viên chưa vào ca (gioVao IS NULL).
     */
    public Attendance findPendingFlexibleShiftForDate(int userId, Date date) {
        if (date == null) {
            return null;
        }
        EntityManager em = JpaUtils.getEntityManager();
        try {
            List<Attendance> list = findRecordsByUserAndDateInternal(em, userId, date);
            ShiftWindow currentWindow = resolveShiftWindow(date);
            Attendance genericMatch = null;
            for (Attendance rec : list) {
                if (rec.getGioVao() == null && isFlexibleShift(rec.getTenCa())) {
                    ShiftWindow assignedWindow = resolveShiftWindowByName(rec.getTenCa());
                    if (currentWindow != null && assignedWindow != null && currentWindow.getSlotKey().equals(assignedWindow.getSlotKey())) {
                        return rec;
                    }
                    if (genericMatch == null) {
                        genericMatch = rec;
                    }
                }
            }
            return genericMatch;
        } finally {
            em.close();
        }
    }

    /**
     * Kiểm tra hôm nay nhân viên đã hoàn thành (gioRa IS NOT NULL) ca thuộc khung window chưa.
     */
    public Attendance findCompletedShiftForWindow(int userId, Date date, ShiftWindow window) {
        if (date == null || window == null) {
            return null;
        }
        EntityManager em = JpaUtils.getEntityManager();
        try {
            List<Attendance> list = findRecordsByUserAndDateInternal(em, userId, date);
            for (Attendance rec : list) {
                if (rec.getGioRa() != null && matchesShiftSlot(rec.getTenCa(), window)) {
                    return rec;
                }
            }
            return null;
        } finally {
            em.close();
        }
    }

    private Date truncateToDate(Date date) {
        if (date == null) date = new Date();
        Calendar cal = Calendar.getInstance();
        cal.setTime(date);
        cal.set(Calendar.HOUR_OF_DAY, 0);
        cal.set(Calendar.MINUTE, 0);
        cal.set(Calendar.SECOND, 0);
        cal.set(Calendar.MILLISECOND, 0);
        return cal.getTime();
    }

    /**
     * Thêm mới bản ghi chấm công.
     */
    public Attendance create(Attendance attendance) {
        if (attendance == null) {
            throw new IllegalArgumentException("Đối tượng chấm công không được null.");
        }
        EntityManager em = JpaUtils.getEntityManager();
        EntityTransaction tx = em.getTransaction();
        try {
            tx.begin();
            em.persist(attendance);
            tx.commit();
            return attendance;
        } catch (Exception e) {
            if (tx != null && tx.isActive()) {
                tx.rollback();
            }
            LOGGER.log(Level.SEVERE, "Lỗi khi tạo bản ghi chấm công.", e);
            throw new RuntimeException("Lỗi khi tạo bản ghi chấm công.", e);
        } finally {
            em.close();
        }
    }

    /**
     * Cập nhật bản ghi chấm công.
     */
    public Attendance update(Attendance attendance) {
        if (attendance == null) {
            throw new IllegalArgumentException("Đối tượng chấm công không được null.");
        }
        EntityManager em = JpaUtils.getEntityManager();
        EntityTransaction tx = em.getTransaction();
        try {
            tx.begin();
            Attendance updated = em.merge(attendance);
            tx.commit();
            return updated;
        } catch (Exception e) {
            if (tx != null && tx.isActive()) {
                tx.rollback();
            }
            LOGGER.log(Level.SEVERE, "Lỗi khi cập nhật bản ghi chấm công.", e);
            throw new RuntimeException("Lỗi khi cập nhật bản ghi chấm công.", e);
        } finally {
            em.close();
        }
    }

    /**
     * Xóa bản ghi chấm công theo ID.
     */
    public void delete(int id) {
        EntityManager em = JpaUtils.getEntityManager();
        EntityTransaction tx = em.getTransaction();
        try {
            tx.begin();
            Attendance attendance = em.find(Attendance.class, id);
            if (attendance != null) {
                em.remove(attendance);
            }
            tx.commit();
        } catch (Exception e) {
            if (tx != null && tx.isActive()) {
                tx.rollback();
            }
            LOGGER.log(Level.SEVERE, "Lỗi khi xóa bản ghi chấm công id=" + id, e);
            throw new RuntimeException("Lỗi khi xóa bản ghi chấm công.", e);
        } finally {
            em.close();
        }
    }

    /**
     * Tìm bản ghi ca làm việc đang hoạt động (Đã Check-in nhưng Chưa Check-out) của Nhân viên.
     */
    public Attendance findActiveShiftByUser(int userId, Date date) {
        EntityManager em = JpaUtils.getEntityManager();
        try {
            String jpql = "SELECT a FROM Attendance a WHERE a.user.maNguoiDung = :userId AND a.gioVao IS NOT NULL AND a.gioRa IS NULL ORDER BY a.maChamCong DESC";
            TypedQuery<Attendance> query = em.createQuery(jpql, Attendance.class);
            query.setParameter("userId", userId);
            List<Attendance> list = query.getResultList();
            return list.isEmpty() ? null : list.get(0);
        } finally {
            em.close();
        }
    }

    /**
     * Lấy toàn bộ lịch sử chấm công của 1 Nhân viên theo tháng (Lấy mốc năm/tháng từ một ngày).
     */
    public List<Attendance> findByUserMonthly(int userId, int year, int month) {
        if (month < 1 || month > 12) {
            return Collections.emptyList();
        }
        Calendar cal = Calendar.getInstance();
        cal.clear();
        cal.set(year, month - 1, 1, 0, 0, 0);
        cal.set(Calendar.MILLISECOND, 0);
        Date startDate = cal.getTime();
        cal.add(Calendar.MONTH, 1);
        Date endDate = cal.getTime();

        EntityManager em = JpaUtils.getEntityManager();
        try {
            String jpql = "SELECT a FROM Attendance a WHERE a.user.maNguoiDung = :userId "
                    + "AND a.ngayChamCong >= :startDate AND a.ngayChamCong < :endDate "
                    + "ORDER BY a.ngayChamCong DESC, a.maChamCong DESC";
            TypedQuery<Attendance> query = em.createQuery(jpql, Attendance.class);
            query.setParameter("userId", userId);
            query.setParameter("startDate", startDate, TemporalType.DATE);
            query.setParameter("endDate", endDate, TemporalType.DATE);
            return query.getResultList();
        } finally {
            em.close();
        }
    }

    /**
     * Lấy danh sách chấm công mới nhất của 1 Nhân viên.
     */
    public List<Attendance> findByUser(int userId) {
        EntityManager em = JpaUtils.getEntityManager();
        try {
            String jpql = "SELECT a FROM Attendance a WHERE a.user.maNguoiDung = :userId ORDER BY a.ngayChamCong DESC, a.maChamCong DESC";
            TypedQuery<Attendance> query = em.createQuery(jpql, Attendance.class);
            query.setParameter("userId", userId);
            return query.getResultList();
        } finally {
            em.close();
        }
    }

    /**
     * Lấy chuỗi Hash nhanh dữ liệu chấm công hôm nay (MaxId-Count-CheckoutCount) hỗ trợ Polling Realtime.
     */
    public String getTodayAttendanceHash(Date date) {
        if (date == null) {
            return "0-0-0";
        }
        EntityManager em = JpaUtils.getEntityManager();
        try {
            String jpql = "SELECT MAX(a.maChamCong), COUNT(a), SUM(CASE WHEN a.gioRa IS NOT NULL THEN 1L ELSE 0L END) FROM Attendance a WHERE a.ngayChamCong = :date";
            List<Object[]> result = em.createQuery(jpql, Object[].class)
                    .setParameter("date", truncateToDate(date), TemporalType.DATE)
                    .getResultList();
            if (!result.isEmpty() && result.get(0)[0] != null) {
                Object[] row = result.get(0);
                return row[0] + "-" + row[1] + "-" + row[2];
            }
            return "0-0-0";
        } catch (Exception ex) {
            LOGGER.log(Level.WARNING, "Lỗi khi tính hash chấm công theo ngày.", ex);
            return "0-0-0";
        } finally {
            em.close();
        }
    }

    /**
     * Lấy thống kê số lượng nhân viên theo trạng thái trong ngày cụ thể.
     */
    public Map<String, Long> getDailyStats(Date date) {
        Map<String, Long> stats = new HashMap<>();
        stats.put("CoMat", 0L);
        stats.put("DiMuon", 0L);
        stats.put("VeSom", 0L);
        stats.put("Vang", 0L);
        stats.put("NghiPhep", 0L);

        if (date == null) {
            return stats;
        }

        EntityManager em = JpaUtils.getEntityManager();
        try {
            String jpql = "SELECT a.trangThai, COUNT(a) FROM Attendance a WHERE a.ngayChamCong = :date GROUP BY a.trangThai";
            List<Object[]> results = em.createQuery(jpql, Object[].class)
                    .setParameter("date", truncateToDate(date), TemporalType.DATE)
                    .getResultList();

            for (Object[] row : results) {
                String status = (String) row[0];
                Long count = (Long) row[1];
                if (status != null) {
                    stats.put(status.trim(), count);
                }
            }
            return stats;
        } finally {
            em.close();
        }
    }

    /**
     * Tự động điểm danh kết thúc ca (Auto Check-out) cho tất cả nhân viên chưa bấm kết thúc ca mà đã quá giờ ca làm.
     * Return số lượng bản ghi đã được tự động kết thúc ca.
     */
    public int autoCheckoutExpiredShifts(Date now) {
        if (now == null) {
            now = new Date();
        }
        EntityManager em = JpaUtils.getEntityManager();
        EntityTransaction tx = em.getTransaction();
        int countUpdated = 0;
        try {
            String jpql = "SELECT a FROM Attendance a WHERE a.gioVao IS NOT NULL AND a.gioRa IS NULL";
            TypedQuery<Attendance> query = em.createQuery(jpql, Attendance.class);
            List<Attendance> activeList = query.getResultList();

            if (activeList.isEmpty()) {
                return 0;
            }

            tx.begin();
            for (Attendance att : activeList) {
                Date gioVao = att.getGioVao();
                if (gioVao == null) continue;

                Calendar endCal = Calendar.getInstance();
                if (att.getNgayChamCong() != null) {
                    endCal.setTime(att.getNgayChamCong());
                } else {
                    endCal.setTime(gioVao);
                }

                int[] endHm = resolveShiftEndHourMinute(att.getTenCa(), gioVao);
                endCal.set(Calendar.HOUR_OF_DAY, endHm[0]);
                endCal.set(Calendar.MINUTE, endHm[1]);
                endCal.set(Calendar.SECOND, 0);
                endCal.set(Calendar.MILLISECOND, 0);

                Date shiftEndTarget = endCal.getTime();

                // Nếu thời điểm hiện tại bằng hoặc vượt quá mốc hết ca (13:00 / 19:00 / 22:30)
                if (!now.before(shiftEndTarget)) {
                    Date gioRa = shiftEndTarget.after(gioVao) ? shiftEndTarget : now;
                    att.setGioRa(gioRa);

                    long diffMs = gioRa.getTime() - gioVao.getTime();
                    double soGio = 0.0;
                    if (diffMs > 0) {
                        soGio = Math.round((diffMs / (1000.0 * 60.0 * 60.0)) * 10.0) / 10.0;
                    }
                    att.setSoGioLam(soGio);

                    if (isFlexibleShift(att.getTenCa())) {
                        att.setTrangThai("CoMat");
                    }

                    String oldNote = att.getGhiChu();
                    String autoNote = "Tự động điểm danh kết thúc ca (Quên ra ca thủ công)";
                    if (oldNote != null && !oldNote.trim().isEmpty()) {
                        if (!oldNote.contains("Tự động điểm danh kết thúc ca")) {
                            att.setGhiChu(truncateNote(oldNote + " (" + autoNote + ")"));
                        }
                    } else {
                        att.setGhiChu(truncateNote(autoNote));
                    }

                    countUpdated++;
                }
            }
            tx.commit();
            return countUpdated;
        } catch (Exception e) {
            if (tx != null && tx.isActive()) {
                tx.rollback();
            }
            LOGGER.log(Level.SEVERE, "Lỗi khi tự động checkout các ca quá hạn.", e);
            return 0;
        } finally {
            em.close();
        }
    }

    /**
     * Tự động điểm danh VÀO CA ngay tại thời điểm nhân viên Đăng nhập / truy cập hệ thống.
     * Chỉ thực hiện trong khung mở cửa của 3 ca quy định (Sáng, Chiều, Tối).
     * Ưu tiên kích hoạt bản ghi Ca Linh Hoạt do Admin cấp sẵn (luôn tính Có mặt trong khung ca),
     * sau đó mới xét ca cố định bình thường (trễ <= 15 phút tính Có mặt, > 15 phút tính Đi muộn).
     *
     * @param user Nhân viên đăng nhập
     * @param now Thời điểm đăng nhập
     * @return Chuỗi thông báo kết quả tự động điểm danh (hoặc null nếu ngoài khung ca / đã có ca)
     */
    public String autoCheckInOnLogin(User user, Date now) {
        if (user == null) return null;
        if (now == null) now = new Date();

        ShiftWindow activeWindow = resolveShiftWindow(now);
        if (activeWindow == null) {
            return null;
        }

        Date today = truncateToDate(now);
        String timeStr = formatTime(now);
        EntityManager em = JpaUtils.getEntityManager();
        EntityTransaction tx = em.getTransaction();
        try {
            tx.begin();

            // 1. Nếu đã có ca đang mở (gioVao != null && gioRa == null) -> rollback & return null
            List<Attendance> activeShifts = em.createQuery(
                    "SELECT a FROM Attendance a WHERE a.user.maNguoiDung = :userId AND a.gioVao IS NOT NULL AND a.gioRa IS NULL ORDER BY a.maChamCong DESC",
                    Attendance.class)
                    .setParameter("userId", user.getMaNguoiDung())
                    .setMaxResults(1)
                    .getResultList();
            if (!activeShifts.isEmpty()) {
                tx.rollback();
                return null;
            }

            // 2. Truy vấn bản ghi chấm công hôm nay
            List<Attendance> todayRecords = findRecordsByUserAndDateInternal(em, user.getMaNguoiDung(), today);

            // 3. Ưu tiên 1 — Bản ghi Ca Linh Hoạt do Admin gán sẵn (gioVao == null)
            Attendance exactFlexMatch = null;
            Attendance genericFlexMatch = null;
            for (Attendance rec : todayRecords) {
                if (rec.getGioVao() == null && isFlexibleShift(rec.getTenCa())) {
                    ShiftWindow assignedWindow = resolveShiftWindowByName(rec.getTenCa());
                    if (assignedWindow != null) {
                        if (activeWindow.getSlotKey().equals(assignedWindow.getSlotKey()) && exactFlexMatch == null) {
                            exactFlexMatch = rec;
                        }
                    } else if (genericFlexMatch == null) {
                        genericFlexMatch = rec;
                    }
                }
            }

            Attendance pendingFlexible = exactFlexMatch != null ? exactFlexMatch : genericFlexMatch;
            if (pendingFlexible != null) {
                String flexShiftName = buildFlexibleShiftName(activeWindow);
                pendingFlexible.setGioVao(now);
                pendingFlexible.setTenCa(flexShiftName);
                pendingFlexible.setTrangThai("CoMat");
                pendingFlexible.setGhiChu(truncateNote("Ca Linh Hoạt (Admin cấp) - Tự động điểm danh lúc " + timeStr));
                tx.commit();
                return "Đã tự động điểm danh vào " + flexShiftName + " lúc " + timeStr + " (Có mặt)";
            }

            // 4. Ưu tiên 2 — Ca cố định bình thường
            Attendance pendingPlaceholder = null;
            for (Attendance rec : todayRecords) {
                if (matchesShiftSlot(rec.getTenCa(), activeWindow) && (rec.getGioVao() != null || rec.getGioRa() != null)) {
                    tx.rollback();
                    return null;
                }
                if (rec.getGioVao() == null && !isFlexibleShift(rec.getTenCa())
                        && (matchesShiftSlot(rec.getTenCa(), activeWindow)
                            || rec.getTenCa() == null
                            || rec.getTenCa().trim().isEmpty())) {
                    if (pendingPlaceholder == null) {
                        pendingPlaceholder = rec;
                    }
                }
            }

            Calendar shiftStartCal = Calendar.getInstance();
            shiftStartCal.setTime(now);
            shiftStartCal.set(Calendar.HOUR_OF_DAY, activeWindow.getStartHour());
            shiftStartCal.set(Calendar.MINUTE, activeWindow.getStartMinute());
            shiftStartCal.set(Calendar.SECOND, 0);
            shiftStartCal.set(Calendar.MILLISECOND, 0);
            long startMillis = shiftStartCal.getTimeInMillis();
            long graceEndMillis = startMillis + 15L * 60L * 1000L;

            String shiftName = activeWindow.getShiftName();
            String trangThai = "CoMat";
            String ghiChu = "Tự động điểm danh khi đăng nhập (Đúng giờ)";

            if (now.getTime() > graceEndMillis) {
                trangThai = "DiMuon";
                long lateMinutes = Math.max(1L, (now.getTime() - startMillis) / (1000L * 60L));
                ghiChu = truncateNote("Tự động điểm danh khi đăng nhập (Đi muộn " + lateMinutes + " phút)");
            }

            if (pendingPlaceholder != null) {
                pendingPlaceholder.setGioVao(now);
                pendingPlaceholder.setTenCa(shiftName);
                pendingPlaceholder.setTrangThai(trangThai);
                pendingPlaceholder.setGhiChu(ghiChu);
            } else {
                User managedUser = em.getReference(User.class, user.getMaNguoiDung());
                Attendance newAtt = new Attendance(managedUser, today, shiftName, now, null, 0.0, trangThai, ghiChu);
                em.persist(newAtt);
            }

            tx.commit();

            return "Đã tự động điểm danh vào " + shiftName + " lúc " + timeStr + " (" +
                   ("CoMat".equals(trangThai) ? "Có mặt đúng giờ" : ghiChu) + ")";
        } catch (Exception e) {
            if (tx != null && tx.isActive()) {
                tx.rollback();
            }
            LOGGER.log(Level.SEVERE, "Lỗi khi tự động điểm danh lúc đăng nhập cho userId=" + user.getMaNguoiDung(), e);
            return null;
        } finally {
            em.close();
        }
    }
}
