package controller.admin;

import dao.AttendanceDao;
import dao.UserDao;
import entity.Attendance;
import entity.User;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.Date;
import java.util.List;
import java.util.Map;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Servlet xử lý quản lý Chấm công và Tính ca làm việc nhân viên cho Quản trị viên (Admin).
 */
@WebServlet("/admin/attendance")
public class AttendanceServlet extends HttpServlet {
    private static final long serialVersionUID = 1L;
    private static final Logger LOGGER = Logger.getLogger(AttendanceServlet.class.getName());

    private static final DateTimeFormatter DATE_FMT = DateTimeFormatter.ofPattern("yyyy-MM-dd");
    private static final DateTimeFormatter DATETIME_FMT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");

    private AttendanceDao attendanceDao;
    private UserDao userDao;

    @Override
    public void init() throws ServletException {
        attendanceDao = new AttendanceDao();
        userDao = new UserDao();
    }

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        String action = request.getParameter("action");
        if (action == null) {
            action = "list";
        }

        try {
            switch (action) {
                case "edit":
                    showEditForm(request, response);
                    break;
                case "delete":
                    deleteAttendance(request, response);
                    break;
                case "list":
                default:
                    listAttendance(request, response);
                    break;
            }
        } catch (Exception ex) {
            LOGGER.log(Level.SEVERE, "Lỗi xử lý GET /admin/attendance", ex);
            response.sendError(HttpServletResponse.SC_INTERNAL_SERVER_ERROR, "Đã xảy ra lỗi hệ thống.");
        }
    }

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        request.setCharacterEncoding("UTF-8");
        String action = request.getParameter("action");
        if (action == null) {
            action = "insert";
        }

        try {
            switch (action) {
                case "insert":
                    insertAttendance(request, response);
                    break;
                case "update":
                    updateAttendance(request, response);
                    break;
                case "quick-batch":
                    quickBatchAttendance(request, response);
                    break;
                default:
                    listAttendance(request, response);
                    break;
            }
        } catch (Exception ex) {
            LOGGER.log(Level.SEVERE, "Lỗi xử lý POST /admin/attendance", ex);
            response.sendError(HttpServletResponse.SC_INTERNAL_SERVER_ERROR, "Đã xảy ra lỗi hệ thống.");
        }
    }

    // Hiển thị danh sách chấm công & bộ lọc
    private void listAttendance(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        LocalDate selectedLocal = parseDateOrDefault(request.getParameter("date"), LocalDate.now());
        String keyword = request.getParameter("keyword");

        // Tự động quét và điểm danh kết thúc ca cho các ca quá giờ
        attendanceDao.autoCheckoutExpiredShifts(new Date());

        loadAttendanceView(request, toDate(selectedLocal), selectedLocal.format(DATE_FMT), keyword);
        request.getRequestDispatcher("/admin/attendance.jsp").forward(request, response);
    }

    // Đổ dữ liệu cần sửa lên Form
    private void showEditForm(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        Integer id = parseIntSafe(request.getParameter("id"));
        if (id == null) {
            response.sendRedirect(request.getContextPath() + "/admin/attendance");
            return;
        }

        Attendance existingAttendance = attendanceDao.findById(id);
        LocalDate fallbackDate = existingAttendance != null && existingAttendance.getNgayChamCong() != null
                ? toLocalDate(existingAttendance.getNgayChamCong())
                : LocalDate.now();
        LocalDate selectedLocal = parseDateOrDefault(request.getParameter("date"), fallbackDate);

        request.setAttribute("selectedAttendance", existingAttendance);
        request.setAttribute("isEdit", true);
        loadAttendanceView(request, toDate(selectedLocal), selectedLocal.format(DATE_FMT), null);
        request.getRequestDispatcher("/admin/attendance.jsp").forward(request, response);
    }

    // Helper dùng chung nạp danh sách chấm công, nhân viên và thống kê trong ngày
    private void loadAttendanceView(HttpServletRequest request, Date selectedDate, String selectedDateStr, String keyword) {
        List<Attendance> attendanceList = attendanceDao.searchAttendance(selectedDate, keyword);
        List<User> employees = userDao.findAll();
        Map<String, Long> dailyStats = attendanceDao.getDailyStats(selectedDate);

        long totalEmployees = employees.stream().filter(u -> "HoatDong".equalsIgnoreCase(u.getTrangThai())).count();

        request.setAttribute("attendanceList", attendanceList);
        request.setAttribute("employees", employees);
        request.setAttribute("selectedDateStr", selectedDateStr);
        request.setAttribute("keyword", keyword);

        request.setAttribute("totalEmployees", totalEmployees);
        request.setAttribute("coMatCount", dailyStats.getOrDefault("CoMat", 0L));
        request.setAttribute("diMuonCount", dailyStats.getOrDefault("DiMuon", 0L));
        request.setAttribute("veSomCount", dailyStats.getOrDefault("VeSom", 0L));
        request.setAttribute("vangCount", dailyStats.getOrDefault("Vang", 0L));
        request.setAttribute("nghiPhepCount", dailyStats.getOrDefault("NghiPhep", 0L));
    }

    // Thêm bản ghi chấm công thủ công
    private void insertAttendance(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        Integer maNguoiDung = parseIntSafe(request.getParameter("maNguoiDung"));
        User user = maNguoiDung != null ? userDao.findById(maNguoiDung) : null;
        if (user == null) {
            response.sendRedirect(request.getContextPath() + "/admin/attendance");
            return;
        }

        LocalDate ngayChamCongLocal = parseDateOrDefault(request.getParameter("ngayChamCong"), LocalDate.now());
        Date ngayChamCong = toDate(ngayChamCongLocal);
        String tenCa = request.getParameter("tenCa");
        Date gioVao = parseTime(ngayChamCongLocal, request.getParameter("gioVao"));
        Date gioRa = parseTime(ngayChamCongLocal, request.getParameter("gioRa"));
        double soGioLam = resolveWorkingHours(request.getParameter("soGioLam"), gioVao, gioRa);
        String trangThai = request.getParameter("trangThai");
        String ghiChu = request.getParameter("ghiChu");

        FlexibleShiftResult flexResult = resolveAdminShiftData(tenCa, gioVao, gioRa, soGioLam, trangThai, ghiChu);
        if (flexResult.errorMessage != null) {
            request.setAttribute("errorMessage", flexResult.errorMessage);
            loadAttendanceView(request, ngayChamCong, ngayChamCongLocal.format(DATE_FMT), null);
            request.getRequestDispatcher("/admin/attendance.jsp").forward(request, response);
            return;
        }

        Attendance newAtt = new Attendance(user, ngayChamCong, flexResult.tenCa, gioVao, flexResult.gioRa,
                flexResult.soGioLam, flexResult.trangThai, flexResult.ghiChu);
        try {
            attendanceDao.create(newAtt);
            response.sendRedirect(request.getContextPath() + "/admin/attendance?date=" + ngayChamCongLocal.format(DATE_FMT));
        } catch (Exception ex) {
            LOGGER.log(Level.SEVERE, "Không thể thêm bản ghi chấm công cho userId=" + maNguoiDung, ex);
            request.setAttribute("errorMessage", "Không thể thêm chấm công. Vui lòng kiểm tra lại dữ liệu (có thể nhân viên đã được chấm công ngày này).");
            listAttendance(request, response);
        }
    }

    // Cập nhật bản ghi chấm công
    private void updateAttendance(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        Integer id = parseIntSafe(request.getParameter("id"));
        Integer maNguoiDung = parseIntSafe(request.getParameter("maNguoiDung"));
        if (id == null || maNguoiDung == null) {
            response.sendRedirect(request.getContextPath() + "/admin/attendance");
            return;
        }

        Attendance att = attendanceDao.findById(id);
        User user = userDao.findById(maNguoiDung);
        if (att == null || user == null) {
            response.sendRedirect(request.getContextPath() + "/admin/attendance");
            return;
        }

        LocalDate fallbackDate = att.getNgayChamCong() != null ? toLocalDate(att.getNgayChamCong()) : LocalDate.now();
        LocalDate ngayChamCongLocal = parseDateOrDefault(request.getParameter("ngayChamCong"), fallbackDate);
        Date ngayChamCong = toDate(ngayChamCongLocal);
        String tenCa = request.getParameter("tenCa");
        Date gioVao = parseTime(ngayChamCongLocal, request.getParameter("gioVao"));
        Date gioRa = parseTime(ngayChamCongLocal, request.getParameter("gioRa"));
        double soGioLam = resolveWorkingHours(request.getParameter("soGioLam"), gioVao, gioRa);
        String trangThai = request.getParameter("trangThai");
        String ghiChu = request.getParameter("ghiChu");

        FlexibleShiftResult flexResult = resolveAdminShiftData(tenCa, gioVao, gioRa, soGioLam, trangThai, ghiChu);
        if (flexResult.errorMessage != null) {
            request.setAttribute("errorMessage", flexResult.errorMessage);
            request.setAttribute("selectedAttendance", att);
            request.setAttribute("isEdit", true);
            loadAttendanceView(request, ngayChamCong, ngayChamCongLocal.format(DATE_FMT), null);
            request.getRequestDispatcher("/admin/attendance.jsp").forward(request, response);
            return;
        }

        att.setUser(user);
        att.setNgayChamCong(ngayChamCong);
        att.setTenCa(flexResult.tenCa);
        att.setGioVao(gioVao);
        att.setGioRa(flexResult.gioRa);
        att.setSoGioLam(flexResult.soGioLam);
        att.setTrangThai(flexResult.trangThai);
        att.setGhiChu(flexResult.ghiChu);

        try {
            attendanceDao.update(att);
            response.sendRedirect(request.getContextPath() + "/admin/attendance?date=" + ngayChamCongLocal.format(DATE_FMT));
        } catch (Exception ex) {
            LOGGER.log(Level.SEVERE, "Không thể cập nhật bản ghi chấm công id=" + id, ex);
            request.setAttribute("errorMessage", "Không thể cập nhật chấm công. Vui lòng kiểm tra lại dữ liệu.");
            listAttendance(request, response);
        }
    }

    private FlexibleShiftResult resolveAdminShiftData(String rawTenCa, Date gioVao, Date gioRa,
                                                      double soGioLam, String trangThai, String ghiChu) {
        String cleanCa = rawTenCa != null ? rawTenCa.trim() : "";
        String cleanNote = ghiChu != null ? ghiChu.trim() : null;
        if (cleanNote != null && cleanNote.length() > 255) {
            cleanNote = cleanNote.substring(0, 255);
        }

        if (AttendanceDao.isFlexibleShift(cleanCa)) {
            if (gioVao == null) {
                String defaultNote = (cleanNote == null || cleanNote.isEmpty())
                        ? "Admin cấp Ca Linh Hoạt - Chờ nhân viên vào ca"
                        : cleanNote;
                return new FlexibleShiftResult(AttendanceDao.SHIFT_FLEXIBLE_PREFIX, null, 0.0, "CoMat", defaultNote, null);
            }
            AttendanceDao.ShiftWindow window = AttendanceDao.resolveShiftWindow(gioVao);
            if (window == null) {
                String err = "Giờ vào Ca Linh Hoạt phải nằm trong khung mở cửa của 3 ca quy định "
                        + "(Sáng 06:45-13:00, Chiều 13:45-19:00, Tối 19:15-22:30). "
                        + AttendanceDao.getNextShiftHint(gioVao);
                return new FlexibleShiftResult(null, null, 0.0, null, null, err);
            }
            String boundFlexName = AttendanceDao.buildFlexibleShiftName(window);
            String resolvedStatus = (trangThai == null || trangThai.trim().isEmpty()) ? "CoMat" : trangThai.trim();
            return new FlexibleShiftResult(boundFlexName, gioRa, soGioLam, resolvedStatus, cleanNote, null);
        }

        String resolvedStatus = (trangThai == null || trangThai.trim().isEmpty()) ? "CoMat" : trangThai.trim();
        return new FlexibleShiftResult(cleanCa, gioRa, soGioLam, resolvedStatus, cleanNote, null);
    }

    private static final class FlexibleShiftResult {
        final String tenCa;
        final Date gioRa;
        final double soGioLam;
        final String trangThai;
        final String ghiChu;
        final String errorMessage;

        FlexibleShiftResult(String tenCa, Date gioRa, double soGioLam, String trangThai, String ghiChu, String errorMessage) {
            this.tenCa = tenCa;
            this.gioRa = gioRa;
            this.soGioLam = soGioLam;
            this.trangThai = trangThai;
            this.ghiChu = ghiChu;
            this.errorMessage = errorMessage;
        }
    }

    // Xóa bản ghi chấm công
    private void deleteAttendance(HttpServletRequest request, HttpServletResponse response)
            throws IOException {
        Integer id = parseIntSafe(request.getParameter("id"));
        if (id != null) {
            try {
                attendanceDao.delete(id);
            } catch (Exception ex) {
                LOGGER.log(Level.SEVERE, "Không thể xóa bản ghi chấm công id=" + id, ex);
            }
        }

        String dateStr = request.getParameter("date");
        if (isValidDateParam(dateStr)) {
            response.sendRedirect(request.getContextPath() + "/admin/attendance?date=" + dateStr.trim());
        } else {
            response.sendRedirect(request.getContextPath() + "/admin/attendance");
        }
    }

    // Điểm danh nhanh hàng loạt cho toàn bộ nhân viên trong ngày
    private void quickBatchAttendance(HttpServletRequest request, HttpServletResponse response)
            throws IOException {
        String defaultCa = request.getParameter("defaultCa");
        if (defaultCa == null || defaultCa.trim().isEmpty()) {
            defaultCa = "Ca Sáng (07:00 - 13:00)";
        }

        LocalDate targetLocal = parseDateOrDefault(request.getParameter("batchDate"), LocalDate.now());
        Date targetDate = toDate(targetLocal);
        Date gioVao = parseTime(targetLocal, "07:00");
        Date gioRa = parseTime(targetLocal, "13:00");

        List<User> employees = userDao.findAll();
        for (User emp : employees) {
            if ("HoatDong".equalsIgnoreCase(emp.getTrangThai())) {
                Attendance existing = attendanceDao.findByUserAndDate(emp.getMaNguoiDung(), targetDate);
                if (existing == null) {
                    Attendance newAtt = new Attendance(emp, targetDate, defaultCa, gioVao, gioRa, 6.0, "CoMat", "Điểm danh hàng loạt");
                    try {
                        attendanceDao.create(newAtt);
                    } catch (Exception ex) {
                        LOGGER.log(Level.WARNING, "Bỏ qua lỗi tạo chấm công hàng loạt cho userId=" + emp.getMaNguoiDung(), ex);
                    }
                }
            }
        }

        response.sendRedirect(request.getContextPath() + "/admin/attendance?date=" + targetLocal.format(DATE_FMT));
    }

    private double resolveWorkingHours(String soGioLamParam, Date gioVao, Date gioRa) {
        if (soGioLamParam != null && !soGioLamParam.trim().isEmpty()) {
            try {
                return Math.max(0.0, Double.parseDouble(soGioLamParam.trim()));
            } catch (NumberFormatException ignored) {
                return 0.0;
            }
        }
        if (gioVao != null && gioRa != null) {
            long diffMs = gioRa.getTime() - gioVao.getTime();
            if (diffMs > 0) {
                return Math.round((diffMs / (1000.0 * 60.0 * 60.0)) * 10.0) / 10.0;
            }
        }
        return 0.0;
    }

    private static LocalDate parseDateOrDefault(String dateStr, LocalDate fallback) {
        if (dateStr != null && !dateStr.trim().isEmpty()) {
            try {
                return LocalDate.parse(dateStr.trim(), DATE_FMT);
            } catch (DateTimeParseException ignored) {
                // Sử dụng fallback nếu tham số ngày không đúng định dạng yyyy-MM-dd
            }
        }
        return fallback;
    }

    private static boolean isValidDateParam(String dateStr) {
        if (dateStr == null || dateStr.trim().isEmpty()) return false;
        try {
            LocalDate.parse(dateStr.trim(), DATE_FMT);
            return true;
        } catch (DateTimeParseException e) {
            return false;
        }
    }

    private static Date toDate(LocalDate localDate) {
        return Date.from(localDate.atStartOfDay(ZoneId.systemDefault()).toInstant());
    }

    private static LocalDate toLocalDate(Date date) {
        if (date instanceof java.sql.Date) {
            return ((java.sql.Date) date).toLocalDate();
        }
        return date.toInstant().atZone(ZoneId.systemDefault()).toLocalDate();
    }

    private static Date parseTime(LocalDate date, String timeStr) {
        if (date == null || timeStr == null || timeStr.trim().isEmpty()) {
            return null;
        }
        try {
            LocalDateTime ldt = LocalDateTime.parse(date.format(DATE_FMT) + " " + timeStr.trim(), DATETIME_FMT);
            return Date.from(ldt.atZone(ZoneId.systemDefault()).toInstant());
        } catch (DateTimeParseException e) {
            return null;
        }
    }

    private static Integer parseIntSafe(String raw) {
        if (raw == null || raw.trim().isEmpty()) return null;
        try {
            return Integer.parseInt(raw.trim());
        } catch (NumberFormatException e) {
            return null;
        }
    }
}
