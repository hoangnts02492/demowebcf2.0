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
import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Date;
import java.util.List;

/**
 * Servlet xử lý Chấm công & Điểm danh phía Nhân viên (/staff/attendance).
 * Tự động xác định Ca làm việc (Ca Sáng: 7h-11h30, Ca Chiều: 13h-17h, Ca Đêm: 17h30-20h),
 * tự động đánh giá trạng thái Có mặt / Đi muộn / Về sớm và tính số giờ làm.
 */
@WebServlet("/staff/attendance")
public class StaffAttendanceServlet extends HttpServlet {
    private static final long serialVersionUID = 1L;

    private AttendanceDao attendanceDao;
    private UserDao userDao;
    private static final SimpleDateFormat TIME_FORMAT = new SimpleDateFormat("HH:mm");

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

        // Đồng bộ thuộc tính hiển thị tên và avatar tài khoản vào session
        request.getSession().setAttribute("staffName", staffUser.getHoTen());
        request.getSession().setAttribute("adminName", staffUser.getHoTen());
        if (staffUser.getHinhAnh() != null) {
            request.getSession().setAttribute("staffAvatar", staffUser.getHinhAnh());
            request.getSession().setAttribute("adminAvatar", staffUser.getHinhAnh());
        }

        Date today = Calendar.getInstance().getTime();

        // 1. Tìm bản ghi ca làm việc đang hoạt động (Đã vào ca nhưng chưa ra ca)
        Attendance activeShift = attendanceDao.findActiveShiftByUser(staffUser.getMaNguoiDung(), today);

        // 2. Tìm bản ghi chấm công đã hoàn thành hôm nay (nếu có)
        Attendance todayCompletedShift = attendanceDao.findByUserAndDate(staffUser.getMaNguoiDung(), today);

        // 3. Tự động nhận diện ca làm đề xuất cho giờ hiện tại
        ShiftConfig currentShiftConfig = determineShiftConfig(today);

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
                    } else if ("DiMuon".equalsIgnoreCase(att.getTrangThai())) {
                        lateCount++;
                    }
                }
            }
        }

        // Kiểm tra xem nhân viên đã hoàn thành (Ra ca) ca làm của khung giờ hiện tại hay chưa
        boolean isCurrentShiftCompleted = false;
        String completedShiftName = "";
        String nextShiftMessage = "";

        if (activeShift == null && todayCompletedShift != null && todayCompletedShift.getGioRa() != null) {
            String completedCa = todayCompletedShift.getTenCa();
            Calendar currentCal = Calendar.getInstance();
            int currentMinutes = currentCal.get(Calendar.HOUR_OF_DAY) * 60 + currentCal.get(Calendar.MINUTE);

            if (completedCa != null) {
                if (completedCa.contains("Sáng") && currentMinutes < 12 * 60 + 30) {
                    isCurrentShiftCompleted = true;
                    completedShiftName = "Ca Sáng (07:00 - 11:30)";
                    nextShiftMessage = "Bạn đã hoàn thành và Ra ca cho Ca Sáng hôm nay. Hệ thống sẽ mở lại điểm danh cho Ca Chiều (từ 13:00)!";
                } else if (completedCa.contains("Chiều") && currentMinutes >= 12 * 60 + 30 && currentMinutes < 17 * 60 + 15) {
                    isCurrentShiftCompleted = true;
                    completedShiftName = "Ca Chiều (13:00 - 17:00)";
                    nextShiftMessage = "Bạn đã hoàn thành và Ra ca cho Ca Chiều hôm nay. Hệ thống sẽ mở lại điểm danh cho Ca Đêm (từ 17:30)!";
                } else if (completedCa.contains("Đêm") && currentMinutes >= 17 * 60 + 15) {
                    isCurrentShiftCompleted = true;
                    completedShiftName = "Ca Đêm (17:30 - 20:00)";
                    nextShiftMessage = "Bạn đã hoàn thành và Ra ca cho Ca Đêm hôm nay. Hệ thống sẽ mở lại điểm danh cho Ca Sáng ngày mai (từ 07:00)!";
                }
            }
        }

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
            // Nghiệp vụ VÀO CA (CHECK-IN)
            Attendance existingActive = attendanceDao.findActiveShiftByUser(staffUser.getMaNguoiDung(), now);
            if (existingActive == null) {
                String selectedCa = request.getParameter("tenCa");
                ShiftConfig config;

                if (selectedCa != null && !selectedCa.trim().isEmpty()) {
                    config = parseShiftConfigByName(selectedCa);
                } else {
                    config = determineShiftConfig(now);
                }

                // Kiểm tra trạng thái đi làm: Cho phép trễ 15 phút so với giờ bắt đầu ca
                Calendar shiftStartCal = Calendar.getInstance();
                shiftStartCal.setTime(now);
                shiftStartCal.set(Calendar.HOUR_OF_DAY, config.getStartHour());
                shiftStartCal.set(Calendar.MINUTE, config.getStartMinute() + 15); // Cho phép trễ 15p
                shiftStartCal.set(Calendar.SECOND, 0);

                String trangThai = "CoMat";
                String ghiChu = "Vào ca đúng giờ";
                if (now.after(shiftStartCal.getTime())) {
                    trangThai = "DiMuon";
                    long lateMinutes = (now.getTime() - (shiftStartCal.getTimeInMillis() - 15 * 60 * 1000)) / (1000 * 60);
                    ghiChu = "Đi muộn " + lateMinutes + " phút";
                }

                Attendance newAtt = new Attendance(staffUser, now, config.getShiftName(), now, null, 0.0, trangThai, ghiChu);
                try {
                    attendanceDao.create(newAtt);
                    request.getSession().setAttribute("staffSuccessMsg", "Vào ca thành công! Trạng thái: " + 
                            ("CoMat".equals(trangThai) ? "Có mặt (Đúng giờ)" : "Đi muộn (" + ghiChu + ")"));
                } catch (Exception ex) {
                    request.getSession().setAttribute("staffErrorMsg", "Lỗi vào ca: " + ex.getMessage());
                }
            }
        } else if ("checkout".equalsIgnoreCase(action)) {
            // Nghiệp vụ RA CA (CHECK-OUT)
            int attId = 0;
            String attIdStr = request.getParameter("maChamCong");
            if (attIdStr != null && !attIdStr.trim().isEmpty()) {
                try { attId = Integer.parseInt(attIdStr); } catch (Exception ignored) {}
            }

            Attendance activeAtt = null;
            if (attId > 0) {
                activeAtt = attendanceDao.findById(attId);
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

                // Kiểm tra xem có ra ca sớm không
                ShiftConfig config = parseShiftConfigByName(activeAtt.getTenCa());
                Calendar shiftEndCal = Calendar.getInstance();
                shiftEndCal.setTime(now);
                shiftEndCal.set(Calendar.HOUR_OF_DAY, config.getEndHour());
                shiftEndCal.set(Calendar.MINUTE, config.getEndMinute() - 10); // Sớm hơn 10p coi như về sớm

                if (now.before(shiftEndCal.getTime()) && "CoMat".equalsIgnoreCase(activeAtt.getTrangThai())) {
                    activeAtt.setTrangThai("VeSom");
                    activeAtt.setGhiChu("Về sớm lúc " + TIME_FORMAT.format(now));
                }

                try {
                    attendanceDao.update(activeAtt);
                    request.getSession().setAttribute("staffSuccessMsg", "Ra ca thành công! Tổng thời gian làm việc: " + soGio + " giờ.");
                } catch (Exception ex) {
                    request.getSession().setAttribute("staffErrorMsg", "Lỗi ra ca: " + ex.getMessage());
                }
            }
        }

        response.sendRedirect(request.getContextPath() + "/staff/attendance");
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

    // Tự động nhận diện Ca làm việc dựa theo khung giờ hiện tại
    private ShiftConfig determineShiftConfig(Date now) {
        Calendar cal = Calendar.getInstance();
        cal.setTime(now);
        int currentMinutes = cal.get(Calendar.HOUR_OF_DAY) * 60 + cal.get(Calendar.MINUTE);

        // Khung giờ Ca Sáng: 7h00 - 11h30 (07:00 - 11:30)
        // Khung giờ Ca Chiều: 13h00 - 17h00 (13:00 - 17:00)
        // Khung giờ Ca Đêm: 17h30 - 20h00 (17:30 - 20:00)

        if (currentMinutes < 12 * 60 + 15) { // Trước 12h15 -> Ca Sáng
            return new ShiftConfig("Ca Sáng (07:00 - 11:30)", 7, 0, 11, 30);
        } else if (currentMinutes < 17 * 60 + 15) { // 12h15 đến 17h15 -> Ca Chiều
            return new ShiftConfig("Ca Chiều (13:00 - 17:00)", 13, 0, 17, 0);
        } else { // Từ 17h15 trở đi -> Ca Đêm
            return new ShiftConfig("Ca Đêm (17:30 - 20:00)", 17, 30, 20, 0);
        }
    }

    private ShiftConfig parseShiftConfigByName(String shiftName) {
        if (shiftName == null) {
            return new ShiftConfig("Ca Sáng (07:00 - 11:30)", 7, 0, 11, 30);
        }
        if (shiftName.contains("Chiều") || shiftName.contains("13:00")) {
            return new ShiftConfig("Ca Chiều (13:00 - 17:00)", 13, 0, 17, 0);
        } else if (shiftName.contains("Đêm") || shiftName.contains("17:30")) {
            return new ShiftConfig("Ca Đêm (17:30 - 20:00)", 17, 30, 20, 0);
        } else {
            return new ShiftConfig("Ca Sáng (07:00 - 11:30)", 7, 0, 11, 30);
        }
    }

    // Inner Helper Class chứa cấu hình giờ Ca làm việc
    public static class ShiftConfig {
        private String shiftName;
        private int startHour;
        private int startMinute;
        private int endHour;
        private int endMinute;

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
