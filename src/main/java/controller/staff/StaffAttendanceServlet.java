package controller.staff;

import dao.AttendanceDao;
import dao.UserDao;
import entity.Attendance;
import entity.User;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;

import java.io.IOException;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.Calendar;
import java.util.Date;
import java.util.List;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Servlet xử lý Chấm công & Điểm danh phía Nhân viên (/staff/attendance).
 * Tự động xác định Ca làm việc (Ca Sáng: 07:00-13:00, Ca Chiều: 14:00-19:00, Ca Tối: 19:30-22:30),
 * tự động đánh giá trạng thái Có mặt / Đi muộn / Về sớm và tính số giờ làm.
 */
@WebServlet("/staff/attendance")
public class StaffAttendanceServlet extends HttpServlet {
    private static final long serialVersionUID = 1L;
    private static final Logger LOGGER = Logger.getLogger(StaffAttendanceServlet.class.getName());
    private static final DateTimeFormatter TIME_FORMATTER = DateTimeFormatter.ofPattern("HH:mm");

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
        User staffUser = getLoggedInUser(request);
        if (staffUser == null) {
            response.sendRedirect(request.getContextPath() + "/admin/login");
            return;
        }

        // Đồng bộ thuộc tính hiển thị tên và avatar tài khoản nhân viên vào session
        request.getSession().setAttribute("staffName", staffUser.getHoTen());
        if (staffUser.getHinhAnh() != null) {
            request.getSession().setAttribute("staffAvatar", staffUser.getHinhAnh());
        }

        Date today = new Date();

        // 0. Tự động kiểm tra và điểm danh kết thúc ca cho các ca quá giờ
        attendanceDao.autoCheckoutExpiredShifts(today);

        // 0b. Tự động điểm danh vào ca nếu đang trong khung ca quy định và chưa vào ca
        String autoCheckInMsg = attendanceDao.autoCheckInOnLogin(staffUser, today);
        if (autoCheckInMsg != null && request.getSession().getAttribute("staffSuccessMsg") == null) {
            request.getSession().setAttribute("staffSuccessMsg", autoCheckInMsg);
        }

        // 1. Tìm bản ghi ca làm việc đang hoạt động (Đã vào ca nhưng chưa ra ca)
        Attendance activeShift = attendanceDao.findActiveShiftByUser(staffUser.getMaNguoiDung(), today);

        // 2. Xác định khung ca hiện tại & bản ghi Ca Linh Hoạt đang chờ (nếu Admin đã cấp)
        AttendanceDao.ShiftWindow currentWindow = AttendanceDao.resolveShiftWindow(today);
        Attendance pendingFlexibleShift = attendanceDao.findPendingFlexibleShiftForDate(staffUser.getMaNguoiDung(), today);
        Attendance completedInWindow = currentWindow != null
                ? attendanceDao.findCompletedShiftForWindow(staffUser.getMaNguoiDung(), today, currentWindow)
                : null;
        Attendance todayCompletedShift = completedInWindow != null
                ? completedInWindow
                : attendanceDao.findByUserAndDate(staffUser.getMaNguoiDung(), today);

        // 3. Cấu hình ca hiện tại cho JSP (null nếu ngoài khung giờ làm việc)
        ShiftConfig currentShiftConfig = currentWindow != null
                ? new ShiftConfig(currentWindow.getShiftName(), currentWindow.getStartHour(), currentWindow.getStartMinute(),
                        currentWindow.getEndHour(), currentWindow.getEndMinute())
                : null;

        // 4. Lấy lịch sử chấm công cá nhân của nhân viên
        List<Attendance> personalHistory = attendanceDao.findByUser(staffUser.getMaNguoiDung());

        // 5. Tính toán các chỉ số cá nhân trong tháng
        int totalShiftsThisMonth = 0;
        double totalHoursThisMonth = 0.0;
        int onTimeCount = 0;
        int lateCount = 0;

        Calendar cal = Calendar.getInstance();
        int currentMonth = cal.get(Calendar.MONTH);
        int currentYear = cal.get(Calendar.YEAR);

        for (Attendance att : personalHistory) {
            if (att.getNgayChamCong() != null) {
                cal.setTime(att.getNgayChamCong());
                if (cal.get(Calendar.MONTH) == currentMonth && cal.get(Calendar.YEAR) == currentYear) {
                    totalShiftsThisMonth++;
                    totalHoursThisMonth += att.getSoGioLam();
                    if ("CoMat".equalsIgnoreCase(att.getTrangThai())) {
                        onTimeCount++;
                    } else if ("DiMuon".equalsIgnoreCase(att.getTrangThai()) || "VeSom".equalsIgnoreCase(att.getTrangThai())) {
                        lateCount++;
                    }
                }
            }
        }

        // Kiểm tra xem nhân viên đã hoàn thành (Ra ca) ca làm của khung giờ hiện tại hay chưa
        boolean isCurrentShiftCompleted = activeShift == null
                && pendingFlexibleShift == null
                && currentWindow != null
                && completedInWindow != null;
        String completedShiftName = "";
        String nextShiftMessage = "";
        String nextShiftHint = AttendanceDao.getNextShiftHint(today);

        if (isCurrentShiftCompleted) {
            completedShiftName = completedInWindow.getTenCa() != null && !completedInWindow.getTenCa().trim().isEmpty()
                    ? completedInWindow.getTenCa()
                    : currentWindow.getShiftName();
            nextShiftMessage = "Bạn đã hoàn thành và Ra ca cho " + completedShiftName + " hôm nay. " + nextShiftHint;
        }

        String currentShiftDisplay = currentWindow != null
                ? currentWindow.getShiftName().replace(" (", ": ").replace(")", "")
                : "Ngoài giờ làm việc";

        request.setAttribute("staffUser", staffUser);
        request.setAttribute("activeShift", activeShift);
        request.setAttribute("todayCompletedShift", todayCompletedShift);
        request.setAttribute("isCurrentShiftCompleted", isCurrentShiftCompleted);
        request.setAttribute("completedShiftName", completedShiftName);
        request.setAttribute("nextShiftMessage", nextShiftMessage);
        request.setAttribute("currentShiftConfig", currentShiftConfig);
        request.setAttribute("personalHistory", personalHistory);
        request.setAttribute("totalShiftsThisMonth", totalShiftsThisMonth);
        request.setAttribute("totalHoursThisMonth", Math.round(totalHoursThisMonth * 10.0) / 10.0);
        request.setAttribute("onTimeCount", onTimeCount);
        request.setAttribute("lateCount", lateCount);
        request.setAttribute("currentTab", "attendance");

        request.setAttribute("isWithinShiftWindow", currentWindow != null);
        request.setAttribute("currentShiftDisplay", currentShiftDisplay);
        request.setAttribute("nextShiftHint", nextShiftHint);
        request.setAttribute("pendingFlexibleShift", pendingFlexibleShift);

        request.getRequestDispatcher("/staff/attendance.jsp").forward(request, response);
    }

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        User staffUser = getLoggedInUser(request);
        if (staffUser == null) {
            response.sendRedirect(request.getContextPath() + "/admin/login");
            return;
        }

        String action = request.getParameter("action");
        Date now = new Date();

        if ("checkin".equalsIgnoreCase(action)) {
            attendanceDao.autoCheckoutExpiredShifts(now);

            Attendance existingActive = attendanceDao.findActiveShiftByUser(staffUser.getMaNguoiDung(), now);
            if (existingActive != null) {
                response.sendRedirect(request.getContextPath() + "/staff/attendance");
                return;
            }

            AttendanceDao.ShiftWindow currentWindow = AttendanceDao.resolveShiftWindow(now);
            if (currentWindow == null) {
                request.getSession().setAttribute("staffErrorMsg", AttendanceDao.getNextShiftHint(now));
                response.sendRedirect(request.getContextPath() + "/staff/attendance");
                return;
            }

            String selectedCa = request.getParameter("tenCa");
            if (AttendanceDao.isFlexibleShift(selectedCa)) {
                request.getSession().setAttribute("staffErrorMsg",
                        "Nhân viên không được phép tự đổi sang Ca Linh Hoạt. Chỉ Quản trị viên mới có quyền cấp ca này.");
                response.sendRedirect(request.getContextPath() + "/staff/attendance");
                return;
            }

            Attendance pendingFlexibleShift = attendanceDao.findPendingFlexibleShiftForDate(staffUser.getMaNguoiDung(), now);
            if (pendingFlexibleShift != null) {
                AttendanceDao.ShiftWindow assignedWindow = AttendanceDao.resolveShiftWindowByName(pendingFlexibleShift.getTenCa());
                if (assignedWindow == null || AttendanceDao.matchesShiftSlot(pendingFlexibleShift.getTenCa(), currentWindow)) {
                    String flexName = AttendanceDao.buildFlexibleShiftName(currentWindow);
                    pendingFlexibleShift.setGioVao(now);
                    pendingFlexibleShift.setTenCa(flexName);
                    pendingFlexibleShift.setTrangThai("CoMat");
                    pendingFlexibleShift.setGhiChu("Ca Linh Hoạt (Admin cấp) - Vào ca lúc " + formatTime(now));
                    try {
                        attendanceDao.update(pendingFlexibleShift);
                        request.getSession().setAttribute("staffSuccessMsg",
                                "Vào ca thành công! Trạng thái: Có mặt (" + flexName + ")");
                    } catch (Exception ex) {
                        LOGGER.log(Level.SEVERE, "Lỗi vào Ca Linh Hoạt cho userId=" + staffUser.getMaNguoiDung(), ex);
                        request.getSession().setAttribute("staffErrorMsg", "Không thể thực hiện vào ca. Vui lòng thử lại.");
                    }
                    response.sendRedirect(request.getContextPath() + "/staff/attendance");
                    return;
                }
            }

            String resolvedCa = (selectedCa == null || selectedCa.trim().isEmpty())
                    ? currentWindow.getShiftName()
                    : selectedCa.trim();
            if (!AttendanceDao.isAllowedFixedShift(resolvedCa)
                    || !AttendanceDao.matchesShiftSlot(resolvedCa, currentWindow)) {
                request.getSession().setAttribute("staffErrorMsg",
                        "Ca làm việc được chọn không hợp lệ hoặc không thuộc khung giờ hiện tại (" + currentWindow.getShiftName() + ").");
                response.sendRedirect(request.getContextPath() + "/staff/attendance");
                return;
            }

            if (attendanceDao.findCompletedShiftForWindow(staffUser.getMaNguoiDung(), now, currentWindow) != null) {
                request.getSession().setAttribute("staffErrorMsg",
                        "Bạn đã hoàn thành " + currentWindow.getShiftName() + " hôm nay. " + AttendanceDao.getNextShiftHint(now));
                response.sendRedirect(request.getContextPath() + "/staff/attendance");
                return;
            }

            Calendar shiftStartCal = Calendar.getInstance();
            shiftStartCal.setTime(now);
            shiftStartCal.set(Calendar.HOUR_OF_DAY, currentWindow.getStartHour());
            shiftStartCal.set(Calendar.MINUTE, currentWindow.getStartMinute());
            shiftStartCal.set(Calendar.SECOND, 0);
            shiftStartCal.set(Calendar.MILLISECOND, 0);
            long startMillis = shiftStartCal.getTimeInMillis();
            long graceEndMillis = startMillis + 15L * 60L * 1000L;

            String trangThai = "CoMat";
            String ghiChu = "Vào ca đúng giờ";
            if (now.getTime() > graceEndMillis) {
                trangThai = "DiMuon";
                long lateMinutes = Math.max(1L, (now.getTime() - startMillis) / (1000L * 60L));
                ghiChu = "Đi muộn " + lateMinutes + " phút";
            }

            Attendance todayAssigned = attendanceDao.findByUserAndDate(staffUser.getMaNguoiDung(), now);
            boolean canReusePlaceholder = todayAssigned != null
                    && todayAssigned.getGioVao() == null
                    && !AttendanceDao.isFlexibleShift(todayAssigned.getTenCa())
                    && (todayAssigned.getTenCa() == null
                        || todayAssigned.getTenCa().trim().isEmpty()
                        || AttendanceDao.matchesShiftSlot(todayAssigned.getTenCa(), currentWindow));

            try {
                if (canReusePlaceholder) {
                    todayAssigned.setGioVao(now);
                    todayAssigned.setTenCa(resolvedCa);
                    todayAssigned.setTrangThai(trangThai);
                    todayAssigned.setGhiChu(ghiChu);
                    attendanceDao.update(todayAssigned);
                } else {
                    Attendance newAtt = new Attendance(staffUser, now, resolvedCa, now, null, 0.0, trangThai, ghiChu);
                    attendanceDao.create(newAtt);
                }
                request.getSession().setAttribute("staffSuccessMsg", "Vào ca thành công! Trạng thái: " +
                        ("CoMat".equals(trangThai) ? "Có mặt (" + resolvedCa + ")" : "Đi muộn (" + ghiChu + ")"));
            } catch (Exception ex) {
                LOGGER.log(Level.SEVERE, "Lỗi vào ca cho userId=" + staffUser.getMaNguoiDung(), ex);
                request.getSession().setAttribute("staffErrorMsg", "Không thể thực hiện vào ca. Vui lòng thử lại.");
            }
        } else if ("checkout".equalsIgnoreCase(action)) {
            int attId = 0;
            String attIdStr = request.getParameter("maChamCong");
            if (attIdStr != null && !attIdStr.trim().isEmpty()) {
                try {
                    attId = Integer.parseInt(attIdStr.trim());
                } catch (NumberFormatException ignored) {
                    attId = 0;
                }
            }

            Attendance activeAtt = null;
            if (attId > 0) {
                activeAtt = attendanceDao.findById(attId);
                if (activeAtt == null || activeAtt.getUser() == null
                        || activeAtt.getUser().getMaNguoiDung() != staffUser.getMaNguoiDung()) {
                    LOGGER.log(Level.WARNING, "Từ chối thao tác checkout trái phép/không hợp lệ: userId="
                            + staffUser.getMaNguoiDung() + ", maChamCong=" + attId);
                    request.getSession().setAttribute("staffErrorMsg", "Không tìm thấy ca làm việc hợp lệ thuộc tài khoản của bạn.");
                    response.sendRedirect(request.getContextPath() + "/staff/attendance");
                    return;
                }
            } else {
                activeAtt = attendanceDao.findActiveShiftByUser(staffUser.getMaNguoiDung(), now);
            }

            if (activeAtt != null && activeAtt.getGioRa() == null) {
                activeAtt.setGioRa(now);
                Date gioVao = activeAtt.getGioVao();

                double soGio = 0.0;
                if (gioVao != null) {
                    long diffMs = now.getTime() - gioVao.getTime();
                    if (diffMs > 0) {
                        soGio = Math.round((diffMs / (1000.0 * 60.0 * 60.0)) * 10.0) / 10.0;
                    }
                }
                activeAtt.setSoGioLam(soGio);

                if (AttendanceDao.isFlexibleShift(activeAtt.getTenCa())) {
                    activeAtt.setTrangThai("CoMat");
                } else {
                    int[] endHm = AttendanceDao.resolveShiftEndHourMinute(activeAtt.getTenCa(), gioVao);
                    Calendar shiftEndCal = Calendar.getInstance();
                    shiftEndCal.setTime(activeAtt.getNgayChamCong() != null ? activeAtt.getNgayChamCong() : now);
                    shiftEndCal.set(Calendar.HOUR_OF_DAY, endHm[0]);
                    shiftEndCal.set(Calendar.MINUTE, endHm[1]);
                    shiftEndCal.set(Calendar.SECOND, 0);
                    shiftEndCal.set(Calendar.MILLISECOND, 0);
                    shiftEndCal.add(Calendar.MINUTE, -10);

                    if (now.before(shiftEndCal.getTime()) && "CoMat".equalsIgnoreCase(activeAtt.getTrangThai())) {
                        activeAtt.setTrangThai("VeSom");
                        activeAtt.setGhiChu("Về sớm lúc " + formatTime(now));
                    }
                }

                try {
                    attendanceDao.update(activeAtt);

                    HttpSession session = request.getSession(false);
                    if (session != null) {
                        session.invalidate();
                    }

                    String msg = "Đã kết thúc ca làm thành công! (Tổng thời gian: " + soGio + " giờ). Tài khoản đã được đăng xuất an toàn để bàn giao ca.";
                    response.sendRedirect(request.getContextPath() + "/admin/login?msg=" + URLEncoder.encode(msg, StandardCharsets.UTF_8));
                    return;
                } catch (Exception ex) {
                    LOGGER.log(Level.SEVERE, "Lỗi ra ca cho userId=" + staffUser.getMaNguoiDung(), ex);
                    request.getSession().setAttribute("staffErrorMsg", "Không thể kết thúc ca. Vui lòng thử lại.");
                }
            }
        }

        response.sendRedirect(request.getContextPath() + "/staff/attendance");
    }

    private static String formatTime(Date date) {
        return LocalDateTime.ofInstant(Instant.ofEpochMilli(date.getTime()), ZoneId.systemDefault())
                .format(TIME_FORMATTER);
    }

    // Lấy thông tin User đang đăng nhập từ Session
    private User getLoggedInUser(HttpServletRequest request) {
        HttpSession session = request.getSession(false);
        if (session == null) return null;

        String email = (String) session.getAttribute("staffUser");
        if (email == null || email.trim().isEmpty()) {
            email = (String) session.getAttribute("adminEmail");
        }
        if (email == null || email.trim().isEmpty()) {
            email = (String) session.getAttribute("adminUser");
        }

        if (email != null && !email.trim().isEmpty()) {
            return userDao.findByEmail(email.trim());
        }
        return null;
    }

    // Inner Helper Class chứa cấu hình giờ Ca làm việc (Giữ tương thích JSP Contract)
    public static class ShiftConfig {
        private final String shiftName;
        private final int startHour;
        private final int startMinute;
        private final int endHour;
        private final int endMinute;

        public ShiftConfig(String shiftName, int startHour, int startMinute, int endHour, int endMinute) {
            this.shiftName = shiftName;
            this.startHour = startHour;
            this.startMinute = startMinute;
            this.endHour = endHour;
            this.endMinute = endMinute;
        }

        public String getShiftName() { return shiftName; }
        public int getStartHour() { return startHour; }
        public int getStartMinute() { return startMinute; }
        public int getEndHour() { return endHour; }
        public int getEndMinute() { return endMinute; }

        public String getDisplayTime() {
            return String.format("%02d:%02d - %02d:%02d", startHour, startMinute, endHour, endMinute);
        }
    }
}
