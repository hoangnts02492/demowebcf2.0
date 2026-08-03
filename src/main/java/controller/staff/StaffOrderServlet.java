package controller.staff;

import dao.OrderDao;
import dao.UserDao;
import entity.Order;
import entity.User;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;

import java.io.IOException;
import java.util.List;

/**
 * Servlet xử lý danh sách đơn hàng dành cho Nhân viên (Staff Order Management).
 * Tối ưu hóa cập nhật trạng thái nhanh bằng AJAX và nạp dữ liệu siêu tốc.
 */
@WebServlet("/staff/orders")
public class StaffOrderServlet extends HttpServlet {
    private static final long serialVersionUID = 1L;

    private OrderDao orderDao;
    private UserDao userDao;

    @Override
    public void init() throws ServletException {
        orderDao = new OrderDao();
        userDao = new UserDao();
    }

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        
        String action = request.getParameter("action");
        
        // Xử lý yêu cầu Ping ngầm (Heartbeat) để giữ session
        if ("ping".equals(action)) {
            response.setContentType("text/plain");
            response.setCharacterEncoding("UTF-8");
            response.getWriter().write("pong");
            return;
        }

        // Lấy bộ lọc trạng thái từ request parameter
        String statusFilter = request.getParameter("status"); // ChoThanhToan, DangCheBien, DaGiao, DaThanhToan, DaHuy

        List<Order> filteredOrders;

        if (statusFilter == null || statusFilter.trim().isEmpty() || "Active".equals(statusFilter)) {
            // Mặc định: Hiển thị các đơn hàng đang hoạt động (chưa hoàn thành / chưa hủy) lọc từ CSDL
            filteredOrders = orderDao.findActiveOrders();
            request.setAttribute("currentTab", "active");
        } else if ("All".equals(statusFilter)) {
            // Lấy tối đa 100 đơn gần nhất trong lịch sử
            filteredOrders = orderDao.findAll(100);
            request.setAttribute("currentTab", "all");
        } else if ("ChoThanhToan".equals(statusFilter)) {
            // Chờ thanh toán bao gồm ChoThanhToan và DaGiao lọc từ CSDL
            filteredOrders = orderDao.findPendingPaymentOrders();
            request.setAttribute("currentTab", "ChoThanhToan");
        } else {
            // Lọc theo trạng thái cụ thể từ CSDL
            filteredOrders = orderDao.findByStatus(statusFilter, 100);
            request.setAttribute("currentTab", statusFilter);
        }

        // Gửi dữ liệu sang trang JSP
        request.setAttribute("orders", filteredOrders);
        request.getRequestDispatcher("/staff/orders.jsp").forward(request, response);
    }

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        
        request.setCharacterEncoding("UTF-8");
        HttpSession session = request.getSession();

        String action = request.getParameter("action");
        boolean isAjax = "XMLHttpRequest".equals(request.getHeader("X-Requested-With")) || 
                         "true".equalsIgnoreCase(request.getParameter("isAjax"));
        
        if ("update-status".equals(action)) {
            String idStr = request.getParameter("id");
            String status = request.getParameter("status");
            String cancelReason = request.getParameter("cancelReason");

            boolean updateSuccess = false;
            String message = "";

            if (idStr != null && status != null) {
                try {
                    int orderId = Integer.parseInt(idStr);
                    Order order = orderDao.findById(orderId);

                    if (order != null) {
                        String oldStatus = order.getTrangThai();
                        
                        // Cập nhật trạng thái mới
                        order.setTrangThai(status);

                        // Lưu lý do hủy đơn nếu có
                        if ("DaHuy".equals(status) && cancelReason != null && !cancelReason.trim().isEmpty()) {
                            String existingNote = order.getGhiChu() != null ? order.getGhiChu() : "";
                            order.setGhiChu("[Lý do hủy: " + cancelReason.trim() + "] " + existingNote);
                        }

                        // Gán nhân viên xử lý hiện tại nếu đơn hàng chưa có nhân viên hoặc khi nhân viên đổi trạng thái
                        String employeeEmail = (String) session.getAttribute("staffUser");
                        if (employeeEmail == null) employeeEmail = (String) session.getAttribute("adminEmail");
                        if (employeeEmail == null) employeeEmail = (String) session.getAttribute("adminUser");
                        if (employeeEmail != null) {
                            User currentUser = userDao.findByEmail(employeeEmail);
                            if (currentUser != null) {
                                order.setUser(currentUser);
                            }
                        }

                        // Xử lý khấu trừ điểm tích lũy nếu đơn bị hủy
                        if ("DaHuy".equals(status) && !"DaHuy".equals(oldStatus)) {
                            entity.Customer customer = order.getCustomer();
                            if (customer != null) {
                                int pointsToDeduct = (int) (order.getTongTien() / 10000);
                                int currentPoints = customer.getDiemTichLuy();
                                customer.setDiemTichLuy(Math.max(0, currentPoints - pointsToDeduct));
                                new dao.CustomerDao().update(customer);
                            }
                        }

                        orderDao.update(order);
                        updateSuccess = true;
                        message = "Đã cập nhật trạng thái đơn hàng #" + orderId + " thành công!";
                        session.setAttribute("orderSuccess", message);
                    } else {
                        message = "Không tìm thấy đơn hàng #" + orderId;
                        session.setAttribute("orderError", message);
                    }
                } catch (Exception e) {
                    e.printStackTrace();
                    message = "Có lỗi xảy ra: " + e.getMessage();
                    session.setAttribute("orderError", message);
                }
            }

            if (isAjax) {
                response.setContentType("application/json;charset=UTF-8");
                response.getWriter().write("{\"success\":" + updateSuccess + ",\"message\":\"" + message.replace("\"", "\\\"") + "\"}");
                return;
            }
        }

        // Quay lại trang danh sách đơn hàng tương ứng với trạng thái vừa cập nhật
        String status = request.getParameter("status");
        if ("DaThanhToan".equals(status)) {
            response.sendRedirect(request.getContextPath() + "/staff/orders?status=DaThanhToan");
        } else if ("DaHuy".equals(status)) {
            response.sendRedirect(request.getContextPath() + "/staff/orders?status=DaHuy");
        } else {
            response.sendRedirect(request.getContextPath() + "/staff/orders");
        }
    }
}
