package controller.admin;

import dao.CustomerDao;
import dao.OnlineVisitDao;
import entity.Customer;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.Date;
import java.util.List;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Servlet xử lý các chức năng Thêm, Sửa, Xóa, Hiển thị (CRUD) cho đối tượng Khách hàng.
 */
@WebServlet("/admin/customers")
public class CustomerServlet extends HttpServlet {
    private static final long serialVersionUID = 1L;
    private static final Logger LOGGER = Logger.getLogger(CustomerServlet.class.getName());
    private static final String PHONE_REGEX = "^(03|05|07|08|09)\\d{8}$";
    private static final DateTimeFormatter DATE_FMT = DateTimeFormatter.ISO_LOCAL_DATE;

    private CustomerDao customerDao;
    private OnlineVisitDao onlineVisitDao;

    @Override
    public void init() throws ServletException {
        customerDao = new CustomerDao();
        onlineVisitDao = new OnlineVisitDao();
    }

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        String view = request.getParameter("view");
        String action = request.getParameter("action");
        if (action == null) {
            action = "list";
        }

        try {
            if ("top".equals(view) && "list".equals(action)) {
                showTopCustomers(request, response);
                return;
            }

            switch (action) {
                case "edit":
                    showEditForm(request, response);
                    break;
                case "delete":
                    deleteCustomer(request, response);
                    break;
                case "list":
                default:
                    listCustomers(request, response);
                    break;
            }
        } catch (Exception ex) {
            LOGGER.log(Level.SEVERE, "Lỗi xử lý GET /admin/customers", ex);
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
                    insertCustomer(request, response);
                    break;
                case "update":
                    updateCustomer(request, response);
                    break;
                default:
                    listCustomers(request, response);
                    break;
            }
        } catch (Exception ex) {
            LOGGER.log(Level.SEVERE, "Lỗi xử lý POST /admin/customers", ex);
            response.sendError(HttpServletResponse.SC_INTERNAL_SERVER_ERROR, "Đã xảy ra lỗi hệ thống.");
        }
    }

    // Hiển thị danh sách khách hàng
    private void listCustomers(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        List<Customer> customers = customerDao.findAll();
        OnlineVisitDao.VisitStats visitStats = onlineVisitDao.getVisitStats();
        List<CustomerDao.TopCustomerRow> topOne = customerDao.getTopLoyalCustomers(null, null, 1);

        request.setAttribute("customers", customers);
        request.setAttribute("onlineVisitsToday", visitStats.getToday());
        request.setAttribute("onlineVisitsThisMonth", visitStats.getThisMonth());
        request.setAttribute("onlineVisitsTotal", visitStats.getTotal());
        request.setAttribute("totalCustomersCount", customers.size());
        request.setAttribute("topLoyalCustomerName", topOne.isEmpty() ? "Chưa có dữ liệu" : topOne.get(0).getMaskedHoTen());
        request.setAttribute("topLoyalCustomerPoints", topOne.isEmpty() ? 0 : topOne.get(0).getTongDiemTichLuy());

        request.getRequestDispatcher("/admin/customers.jsp").forward(request, response);
    }

    // Đổ dữ liệu khách hàng cần sửa lên Form
    private void showEditForm(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        Integer id = parseIntSafe(request.getParameter("id"));
        if (id == null) {
            response.sendRedirect(request.getContextPath() + "/admin/customers");
            return;
        }

        Customer existingCustomer = customerDao.findById(id);
        if (existingCustomer == null) {
            response.sendRedirect(request.getContextPath() + "/admin/customers");
            return;
        }

        request.setAttribute("selectedCustomer", existingCustomer);
        request.setAttribute("isEdit", true);
        listCustomers(request, response);
    }

    // Thêm mới khách hàng
    private void insertCustomer(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        Customer draft = new Customer();
        String validationError = bindAndValidateCustomer(request, draft, null);
        if (validationError != null) {
            request.setAttribute("errorMessage", validationError);
            request.setAttribute("selectedCustomer", draft);
            listCustomers(request, response);
            return;
        }

        try {
            draft.setTongDiemTichLuy(draft.getDiemTichLuy());
            customerDao.create(draft);
            response.sendRedirect(request.getContextPath() + "/admin/customers");
        } catch (Exception ex) {
            LOGGER.log(Level.SEVERE, "Lỗi thêm mới khách hàng", ex);
            request.setAttribute("errorMessage", "Không thể thêm khách hàng. Số điện thoại hoặc email có thể đã tồn tại.");
            request.setAttribute("selectedCustomer", draft);
            listCustomers(request, response);
        }
    }

    // Cập nhật thông tin khách hàng
    private void updateCustomer(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        Integer id = parseIntSafe(request.getParameter("id"));
        if (id == null) {
            response.sendRedirect(request.getContextPath() + "/admin/customers");
            return;
        }

        Customer customer = customerDao.findById(id);
        if (customer == null) {
            response.sendRedirect(request.getContextPath() + "/admin/customers");
            return;
        }

        int oldDiem = customer.getDiemTichLuy();
        int oldTongDiem = customer.getTongDiemTichLuy();

        String validationError = bindAndValidateCustomer(request, customer, id);
        int newDiem = customer.getDiemTichLuy();
        if (newDiem > oldDiem) {
            customer.setTongDiemTichLuy(oldTongDiem + (newDiem - oldDiem));
        } else {
            customer.setTongDiemTichLuy(oldTongDiem);
        }

        if (validationError != null) {
            request.setAttribute("errorMessage", validationError);
            request.setAttribute("selectedCustomer", customer);
            request.setAttribute("isEdit", true);
            listCustomers(request, response);
            return;
        }

        try {
            customerDao.update(customer);
            response.sendRedirect(request.getContextPath() + "/admin/customers");
        } catch (Exception ex) {
            LOGGER.log(Level.SEVERE, "Lỗi cập nhật khách hàng id=" + id, ex);
            request.setAttribute("errorMessage", "Không thể cập nhật thông tin khách hàng. Vui lòng thử lại.");
            request.setAttribute("selectedCustomer", customer);
            request.setAttribute("isEdit", true);
            listCustomers(request, response);
        }
    }

    // Xóa khách hàng
    private void deleteCustomer(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        Integer id = parseIntSafe(request.getParameter("id"));
        if (id == null) {
            response.sendRedirect(request.getContextPath() + "/admin/customers");
            return;
        }

        try {
            customerDao.delete(id);
            response.sendRedirect(request.getContextPath() + "/admin/customers");
        } catch (Exception ex) {
            LOGGER.log(Level.WARNING, "Không thể xóa khách hàng id=" + id, ex);
            request.setAttribute("errorMessage", "Không thể xóa khách hàng này vì đã có dữ liệu hóa đơn liên quan.");
            listCustomers(request, response);
        }
    }

    // Helper gắn dữ liệu và kiểm tra hợp lệ SĐT, Email, Điểm tích lũy dùng chung cho Thêm & Sửa
    private String bindAndValidateCustomer(HttpServletRequest request, Customer target, Integer excludeId) {
        String hoTen = trimOrNull(request.getParameter("hoTen"));
        String soDienThoai = trimOrNull(request.getParameter("soDienThoai"));
        String email = trimOrNull(request.getParameter("email"));
        String diemStr = trimOrNull(request.getParameter("diemTichLuy"));
        String trangThai = trimOrNull(request.getParameter("trangThai"));

        if (email != null && email.isEmpty()) email = null;
        if (trangThai == null || trangThai.isEmpty()) trangThai = "HoatDong";

        target.setHoTen(hoTen);
        target.setSoDienThoai(soDienThoai);
        target.setEmail(email);
        target.setTrangThai(trangThai);

        if (hoTen == null || hoTen.isEmpty()) {
            return "Họ tên khách hàng không được để trống!";
        }

        int diemTichLuy = 0;
        if (diemStr != null && !diemStr.isEmpty()) {
            Integer parsedDiem = parseIntSafe(diemStr);
            if (parsedDiem == null || parsedDiem < 0) {
                return "Điểm tích lũy phải là số nguyên không âm (>= 0)!";
            }
            diemTichLuy = parsedDiem;
        }
        target.setDiemTichLuy(diemTichLuy);

        if (soDienThoai == null || !soDienThoai.matches(PHONE_REGEX)) {
            return "Số điện thoại không hợp lệ! Vui lòng nhập 10 chữ số bắt đầu bằng các đầu số 03, 05, 07, 08 hoặc 09 (Ví dụ: 0912345678, 0381234567).";
        }

        Customer checkPhone = customerDao.findByPhone(soDienThoai);
        if (checkPhone != null && (excludeId == null || checkPhone.getMaKhachHang() != excludeId)) {
            return "Số điện thoại này đã được đăng ký bởi khách hàng khác!";
        }

        if (email != null) {
            Customer checkEmail = customerDao.findByEmail(email);
            if (checkEmail != null && (excludeId == null || checkEmail.getMaKhachHang() != excludeId)) {
                return "Email này đã được đăng ký bởi khách hàng khác!";
            }
        }

        return null;
    }

    // Hiển thị bảng xếp hạng Khách Hàng Thân Thiết & thống kê lượt truy cập online
    private void showTopCustomers(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        ZoneId zone = ZoneId.systemDefault();
        LocalDate today = LocalDate.now(zone);

        LocalDate localStart = parseLocalDateSafe(request.getParameter("startDate"));
        LocalDate localEnd = parseLocalDateSafe(request.getParameter("endDate"));
        if (localStart != null && localEnd != null && localStart.isAfter(localEnd)) {
            LocalDate tmp = localStart;
            localStart = localEnd;
            localEnd = tmp;
        }

        Date queryStart = localStart != null ? Date.from(localStart.atStartOfDay(zone).toInstant()) : null;
        Date queryEnd = localEnd != null ? Date.from(localEnd.plusDays(1).atStartOfDay(zone).toInstant()) : null;
        boolean isPeriodFiltered = (localStart != null || localEnd != null);

        List<CustomerDao.TopCustomerRow> topCustomers = customerDao.getTopLoyalCustomers(queryStart, queryEnd, 50);
        OnlineVisitDao.VisitStats visitStats = onlineVisitDao.getVisitStats();

        int rankedCustomersCount = topCustomers.size();
        String top1CustomerName = topCustomers.isEmpty() ? "Chưa có dữ liệu" : topCustomers.get(0).getMaskedHoTen();
        int top1CustomerPoints = topCustomers.isEmpty()
                ? 0
                : (isPeriodFiltered ? topCustomers.get(0).getPeriodEarnedPoints() : topCustomers.get(0).getTongDiemTichLuy());

        long sumLifetimePoints = 0L;
        for (CustomerDao.TopCustomerRow row : topCustomers) {
            sumLifetimePoints += row.getTongDiemTichLuy();
        }

        StringBuilder labelsJson = new StringBuilder("[");
        StringBuilder pointsJson = new StringBuilder("[");
        StringBuilder ordersJson = new StringBuilder("[");
        int chartLimit = Math.min(10, topCustomers.size());
        for (int i = 0; i < chartLimit; i++) {
            CustomerDao.TopCustomerRow row = topCustomers.get(i);
            if (i > 0) {
                labelsJson.append(',');
                pointsJson.append(',');
                ordersJson.append(',');
            }
            int displayPoints = isPeriodFiltered ? row.getPeriodEarnedPoints() : row.getTongDiemTichLuy();
            labelsJson.append('"').append(escapeJson(row.getMaskedHoTen())).append('"');
            pointsJson.append(displayPoints);
            ordersJson.append(row.getSoDonMua());
        }
        labelsJson.append(']');
        pointsJson.append(']');
        ordersJson.append(']');

        request.setAttribute("topCustomers", topCustomers);
        request.setAttribute("visitStats", visitStats);
        request.setAttribute("onlineVisitsToday", visitStats.getToday());
        request.setAttribute("onlineVisitsThisMonth", visitStats.getThisMonth());
        request.setAttribute("onlineVisitsTotal", visitStats.getTotal());
        request.setAttribute("rankedCustomersCount", rankedCustomersCount);
        request.setAttribute("top1CustomerName", top1CustomerName);
        request.setAttribute("top1CustomerPoints", top1CustomerPoints);
        request.setAttribute("sumLifetimePoints", sumLifetimePoints);
        request.setAttribute("chartLabelsJson", labelsJson.toString());
        request.setAttribute("chartPointsJson", pointsJson.toString());
        request.setAttribute("chartOrdersJson", ordersJson.toString());
        request.setAttribute("startDateStr", localStart != null ? localStart.format(DATE_FMT) : "");
        request.setAttribute("endDateStr", localEnd != null ? localEnd.format(DATE_FMT) : "");
        request.setAttribute("currentMonthStart", today.withDayOfMonth(1).format(DATE_FMT));
        request.setAttribute("currentMonthEnd", today.format(DATE_FMT));
        request.setAttribute("isPeriodFiltered", isPeriodFiltered);

        request.getRequestDispatcher("/admin/customer-top.jsp").forward(request, response);
    }

    private static LocalDate parseLocalDateSafe(String raw) {
        if (raw == null || raw.trim().isEmpty()) {
            return null;
        }
        try {
            return LocalDate.parse(raw.trim(), DATE_FMT);
        } catch (DateTimeParseException e) {
            return null;
        }
    }

    private static String escapeJson(String input) {
        if (input == null) {
            return "";
        }
        StringBuilder sb = new StringBuilder(input.length());
        for (int i = 0; i < input.length(); i++) {
            char ch = input.charAt(i);
            switch (ch) {
                case '"': sb.append("\\\""); break;
                case '\\': sb.append("\\\\"); break;
                case '/': sb.append("\\/"); break;
                case '<': sb.append("\\u003c"); break;
                case '>': sb.append("\\u003e"); break;
                case '\b': sb.append("\\b"); break;
                case '\f': sb.append("\\f"); break;
                case '\n': sb.append("\\n"); break;
                case '\r': sb.append("\\r"); break;
                case '\t': sb.append("\\t"); break;
                default:
                    if (ch < ' ') {
                        sb.append(String.format("\\u%04x", (int) ch));
                    } else {
                        sb.append(ch);
                    }
            }
        }
        return sb.toString();
    }

    private static String trimOrNull(String val) {
        return val != null ? val.trim() : null;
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
