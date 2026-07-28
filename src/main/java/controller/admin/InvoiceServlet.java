package controller.admin;

import dao.CustomerDao;
import dao.DrinkDao;
import dao.OrderDao;
import dao.TableDao;
import dao.UserDao;
import entity.Customer;
import entity.Drink;
import entity.Order;
import entity.OrderDetail;
import entity.Table;
import entity.User;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;

import java.io.IOException;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Date;
import java.util.List;

/**
 * Servlet quản lý hóa đơn dành riêng cho Quản trị viên (Admin).
 * Cho phép xem theo ngày, lọc trạng thái, xem chi tiết, thêm mới, sửa và xóa hóa đơn.
 */
@WebServlet("/admin/invoices")
public class InvoiceServlet extends HttpServlet {
    private static final long serialVersionUID = 1L;

    private OrderDao orderDao;
    private TableDao tableDao;
    private CustomerDao customerDao;
    private DrinkDao drinkDao;
    private UserDao userDao;

    @Override
    public void init() throws ServletException {
        orderDao = new OrderDao();
        tableDao = new TableDao();
        customerDao = new CustomerDao();
        drinkDao = new DrinkDao();
        userDao = new UserDao();
    }

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        
        String action = request.getParameter("action");
        if ("delete".equals(action)) {
            deleteInvoice(request, response);
            return;
        }

        listInvoices(request, response);
    }

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        
        request.setCharacterEncoding("UTF-8");
        String action = request.getParameter("action");

        if ("insert".equals(action)) {
            insertInvoice(request, response);
        } else if ("update".equals(action)) {
            updateInvoice(request, response);
        } else {
            response.sendRedirect(request.getContextPath() + "/admin/invoices");
        }
    }

    // Hiển thị danh sách hóa đơn theo ngày & trạng thái
    private void listInvoices(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        
        SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd");
        String dateParam = request.getParameter("date");
        String statusParam = request.getParameter("status");

        if (statusParam == null || statusParam.trim().isEmpty()) {
            statusParam = "All";
        }

        Date selectedDate = null;
        Date startDate = null;
        Date endDate = null;

        if (dateParam == null || dateParam.trim().isEmpty()) {
            selectedDate = new Date();
            dateParam = sdf.format(selectedDate);
        } else if (!"all".equalsIgnoreCase(dateParam)) {
            try {
                selectedDate = sdf.parse(dateParam);
            } catch (Exception e) {
                selectedDate = new Date();
                dateParam = sdf.format(selectedDate);
            }
        }

        if (selectedDate != null) {
            Calendar cal = Calendar.getInstance();
            cal.setTime(selectedDate);
            cal.set(Calendar.HOUR_OF_DAY, 0);
            cal.set(Calendar.MINUTE, 0);
            cal.set(Calendar.SECOND, 0);
            cal.set(Calendar.MILLISECOND, 0);
            startDate = cal.getTime();

            cal.set(Calendar.HOUR_OF_DAY, 23);
            cal.set(Calendar.MINUTE, 59);
            cal.set(Calendar.SECOND, 59);
            cal.set(Calendar.MILLISECOND, 999);
            endDate = cal.getTime();
        }

        // Lấy danh sách hóa đơn theo thời gian & trạng thái
        List<Order> orders = orderDao.findByDateRange(startDate, endDate, statusParam);

        // Tính các chỉ số KPI thống kê trong khoảng thời gian đã chọn
        long totalOrdersCount = orders.size();
        double totalRevenue = 0.0;
        long completedCount = 0;
        long pendingCount = 0;
        long cancelledCount = 0;

        for (Order o : orders) {
            if ("DaThanhToan".equals(o.getTrangThai())) {
                totalRevenue += o.getTongTien();
                completedCount++;
            } else if ("DaHuy".equals(o.getTrangThai())) {
                cancelledCount++;
            } else {
                pendingCount++;
            }
        }

        // Lấy danh sách hỗ trợ tạo/sửa hóa đơn
        List<Table> tables = tableDao.findAll();
        List<Customer> customers = customerDao.findAll();
        List<Drink> drinks = drinkDao.findAll();
        List<User> users = userDao.findAll();

        request.setAttribute("orders", orders);
        request.setAttribute("selectedDate", dateParam);
        request.setAttribute("selectedStatus", statusParam);

        request.setAttribute("totalOrdersCount", totalOrdersCount);
        request.setAttribute("totalRevenue", totalRevenue);
        request.setAttribute("completedCount", completedCount);
        request.setAttribute("pendingCount", pendingCount);
        request.setAttribute("cancelledCount", cancelledCount);

        request.setAttribute("tables", tables);
        request.setAttribute("customers", customers);
        request.setAttribute("drinks", drinks);
        request.setAttribute("users", users);

        request.getRequestDispatcher("/admin/invoices.jsp").forward(request, response);
    }

    // Thêm hóa đơn mới
    private void insertInvoice(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        
        HttpSession session = request.getSession();
        try {
            String customerPhone = request.getParameter("customerPhone");
            String tableIdStr = request.getParameter("tableId");
            String loaiHoaDon = request.getParameter("loaiHoaDon");
            String trangThai = request.getParameter("trangThai");
            String ghiChu = request.getParameter("ghiChu");

            Customer customer = null;
            if (customerPhone != null && !customerPhone.trim().isEmpty()) {
                customer = customerDao.findByPhone(customerPhone.trim());
            }

            Table table = null;
            if (tableIdStr != null && !tableIdStr.trim().isEmpty()) {
                try {
                    int tableId = Integer.parseInt(tableIdStr);
                    table = tableDao.findById(tableId);
                } catch (Exception ignored) {}
            }

            // Gán nhân viên tạo đơn nếu có
            User currentUser = null;
            String adminEmail = (String) session.getAttribute("adminUser");
            if (adminEmail != null) {
                currentUser = userDao.findByEmail(adminEmail);
            }

            Order order = new Order();
            order.setNgayTao(new Date());
            order.setLoaiHoaDon(loaiHoaDon != null ? loaiHoaDon : "TaiCho");
            order.setTrangThai(trangThai != null ? trangThai : "ChoThanhToan");
            order.setGhiChu(ghiChu);
            order.setCustomer(customer);
            order.setTable(table);
            order.setUser(currentUser);

            // Xử lý danh sách món
            String[] drinkIds = request.getParameterValues("drinkId");
            String[] quantities = request.getParameterValues("quantity");
            String[] notes = request.getParameterValues("itemNote");

            double totalAmount = 0.0;
            List<OrderDetail> details = new ArrayList<>();

            if (drinkIds != null && quantities != null) {
                for (int i = 0; i < drinkIds.length; i++) {
                    if (drinkIds[i] != null && !drinkIds[i].trim().isEmpty()) {
                        int drinkId = Integer.parseInt(drinkIds[i]);
                        int qty = Integer.parseInt(quantities[i]);
                        if (qty <= 0) continue;

                        Drink drink = drinkDao.findById(drinkId);
                        if (drink != null) {
                            double price = drink.getGiaCoBan();
                            String itemNote = (notes != null && i < notes.length) ? notes[i] : null;

                            OrderDetail detail = new OrderDetail(qty, price, itemNote, order, drink);
                            details.add(detail);
                            totalAmount += (price * qty);
                        }
                    }
                }
            }

            order.setTongTien(totalAmount);
            order.setOrderDetails(details);

            orderDao.create(order);
            session.setAttribute("adminSuccess", "Đã tạo hóa đơn mới #" + order.getMaHoaDon() + " thành công!");
        } catch (Exception e) {
            e.printStackTrace();
            session.setAttribute("adminError", "Lỗi khi tạo hóa đơn: " + e.getMessage());
        }

        String date = request.getParameter("date");
        response.sendRedirect(request.getContextPath() + "/admin/invoices" + (date != null ? "?date=" + date : ""));
    }

    // Cập nhật thông tin hóa đơn
    private void updateInvoice(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        
        HttpSession session = request.getSession();
        try {
            int id = Integer.parseInt(request.getParameter("id"));
            Order order = orderDao.findById(id);

            if (order != null) {
                String trangThai = request.getParameter("trangThai");
                String loaiHoaDon = request.getParameter("loaiHoaDon");
                String tableIdStr = request.getParameter("tableId");
                String customerPhone = request.getParameter("customerPhone");
                String ghiChu = request.getParameter("ghiChu");
                String tongTienStr = request.getParameter("tongTien");

                if (trangThai != null) order.setTrangThai(trangThai);
                if (loaiHoaDon != null) order.setLoaiHoaDon(loaiHoaDon);
                if (ghiChu != null) order.setGhiChu(ghiChu.trim());

                if (tableIdStr != null && !tableIdStr.trim().isEmpty()) {
                    int tableId = Integer.parseInt(tableIdStr);
                    Table table = tableDao.findById(tableId);
                    order.setTable(table);
                } else {
                    order.setTable(null);
                }

                if (customerPhone != null && !customerPhone.trim().isEmpty()) {
                    Customer customer = customerDao.findByPhone(customerPhone.trim());
                    if (customer != null) {
                        order.setCustomer(customer);
                    }
                }

                if (tongTienStr != null && !tongTienStr.trim().isEmpty()) {
                    order.setTongTien(Double.parseDouble(tongTienStr));
                }

                orderDao.update(order);
                session.setAttribute("adminSuccess", "Đã cập nhật thông tin hóa đơn #" + id + " thành công!");
            } else {
                session.setAttribute("adminError", "Không tìm thấy hóa đơn #" + id);
            }
        } catch (Exception e) {
            e.printStackTrace();
            session.setAttribute("adminError", "Lỗi khi cập nhật hóa đơn: " + e.getMessage());
        }

        String date = request.getParameter("date");
        response.sendRedirect(request.getContextPath() + "/admin/invoices" + (date != null ? "?date=" + date : ""));
    }

    // Xóa hóa đơn
    private void deleteInvoice(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        
        HttpSession session = request.getSession();
        try {
            int id = Integer.parseInt(request.getParameter("id"));
            orderDao.delete(id);
            session.setAttribute("adminSuccess", "Đã xóa hóa đơn #" + id + " khỏi hệ thống thành công!");
        } catch (Exception e) {
            e.printStackTrace();
            session.setAttribute("adminError", "Không thể xóa hóa đơn: " + e.getMessage());
        }

        String date = request.getParameter("date");
        response.sendRedirect(request.getContextPath() + "/admin/invoices" + (date != null ? "?date=" + date : ""));
    }
}
