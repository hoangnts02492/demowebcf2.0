package controller.admin;

import entity.Order;
import jakarta.persistence.EntityManager;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import utils.JpaUtils;

import java.io.IOException;
import java.time.Instant;
import java.time.YearMonth;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Servlet xử lý hiển thị Bảng điều khiển Admin (Dashboard) chứa dữ liệu thống kê thật từ cơ sở dữ liệu.
 * Tối ưu hóa truy vấn theo chỉ mục (SARGable) và tự động reset theo từng tháng.
 */
@WebServlet("/admin/dashboard")
public class DashboardServlet extends HttpServlet {
    private static final long serialVersionUID = 1L;
    private static final Logger LOGGER = Logger.getLogger(DashboardServlet.class.getName());

    private static final DateTimeFormatter YM_FMT = DateTimeFormatter.ofPattern("yyyy-MM");
    private static final DateTimeFormatter DISPLAY_MONTH_FMT = DateTimeFormatter.ofPattern("MM/yyyy");
    private static final DateTimeFormatter ORDER_TIME_FMT = DateTimeFormatter.ofPattern("HH:mm - dd/MM/yyyy");

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {

        ZoneId zone = ZoneId.systemDefault();
        YearMonth targetYm = YearMonth.now(zone);
        String monthParam = request.getParameter("month");
        if (monthParam != null && monthParam.matches("\\d{4}-\\d{2}")) {
            try {
                targetYm = YearMonth.parse(monthParam);
            } catch (DateTimeParseException ignored) {
                // Giữ nguyên tháng hiện tại nếu tham số tháng không hợp lệ (ví dụ: 2026-13)
            }
        }

        Date startDate = Date.from(targetYm.atDay(1).atStartOfDay(zone).toInstant());
        Date endDate = Date.from(targetYm.plusMonths(1).atDay(1).atStartOfDay(zone).toInstant());

        request.setAttribute("selectedMonth", targetYm.format(YM_FMT));
        request.setAttribute("displayMonth", targetYm.format(DISPLAY_MONTH_FMT));

        EntityManager em = JpaUtils.getEntityManager();
        try {
            // 1. Gộp câu truy vấn KPI: Doanh thu & Tổng đơn hàng đã thanh toán trong tháng
            String jpqlKpis = "SELECT COALESCE(SUM(o.tongTien), 0.0), COUNT(o) FROM Order o " +
                              "WHERE o.trangThai = 'DaThanhToan' " +
                              "AND o.ngayTao >= :startDate AND o.ngayTao < :endDate";
            Object[] kpiResult = em.createQuery(jpqlKpis, Object[].class)
                                   .setParameter("startDate", startDate)
                                   .setParameter("endDate", endDate)
                                   .getSingleResult();

            Double totalRevenue = kpiResult[0] != null ? ((Number) kpiResult[0]).doubleValue() : 0.0;
            Long ordersCount = kpiResult[1] != null ? ((Number) kpiResult[1]).longValue() : 0L;

            request.setAttribute("totalRevenue", totalRevenue);
            request.setAttribute("ordersCount", ordersCount);

            // 2. Số lượng món trong thực đơn
            Long drinksCount = em.createQuery("SELECT COUNT(d) FROM Drink d", Long.class).getSingleResult();
            request.setAttribute("drinksCount", drinksCount);

            // 3. Các loại nước bán chạy nhất trong tháng (Top 5)
            String jpqlBestSellers = "SELECT od.drink.tenSanPham, od.drink.category.tenDanhMuc, " +
                                     "SUM(od.soLuong), SUM(od.soLuong * od.donGia) " +
                                     "FROM OrderDetail od " +
                                     "WHERE od.order.trangThai = 'DaThanhToan' " +
                                     "AND od.order.ngayTao >= :startDate AND od.order.ngayTao < :endDate " +
                                     "GROUP BY od.drink.tenSanPham, od.drink.category.tenDanhMuc " +
                                     "ORDER BY SUM(od.soLuong) DESC";
            List<Object[]> bestSellersRaw = em.createQuery(jpqlBestSellers, Object[].class)
                                              .setParameter("startDate", startDate)
                                              .setParameter("endDate", endDate)
                                              .setMaxResults(5)
                                              .getResultList();

            List<Map<String, Object>> bestSellers = new ArrayList<>();
            for (Object[] row : bestSellersRaw) {
                Map<String, Object> map = new HashMap<>();
                map.put("name", row[0]);
                map.put("category", row[1]);
                map.put("soldCount", row[2]);
                map.put("totalSales", row[3]);
                bestSellers.add(map);
            }
            request.setAttribute("bestSellers", bestSellers);

            // 4. Nhân viên xuất sắc của tháng (Top 5)
            String jpqlTopEmployees = "SELECT o.user.hoTen, o.user.role.tenVaiTro, " +
                                      "COUNT(o), SUM(o.tongTien), o.user.hinhAnh " +
                                      "FROM Order o " +
                                      "WHERE o.trangThai = 'DaThanhToan' " +
                                      "AND o.user IS NOT NULL " +
                                      "AND o.ngayTao >= :startDate AND o.ngayTao < :endDate " +
                                      "GROUP BY o.user.hoTen, o.user.role.tenVaiTro, o.user.hinhAnh " +
                                      "ORDER BY SUM(o.tongTien) DESC";
            List<Object[]> topEmployeesRaw = em.createQuery(jpqlTopEmployees, Object[].class)
                                               .setParameter("startDate", startDate)
                                               .setParameter("endDate", endDate)
                                               .setMaxResults(5)
                                               .getResultList();

            List<Map<String, Object>> topEmployees = new ArrayList<>();
            for (Object[] row : topEmployeesRaw) {
                Map<String, Object> map = new HashMap<>();
                map.put("name", row[0]);
                map.put("role", row[1]);
                map.put("orders", row[2]);
                map.put("sales", row[3]);

                String empAvatar = (String) row[4];
                if (empAvatar == null || empAvatar.trim().isEmpty()) {
                    empAvatar = "https://images.unsplash.com/photo-1535713875002-d1d0cf377fde?w=100";
                } else if (!empAvatar.startsWith("http")) {
                    empAvatar = request.getContextPath() + "/admin/images/" + empAvatar;
                }
                map.put("avatar", empAvatar);
                topEmployees.add(map);
            }
            request.setAttribute("topEmployees", topEmployees);

            // 5. Gộp 1 câu truy vấn lấy toàn bộ đơn trong tháng, cắt tối đa 5 đơn cho recentTransactions
            String jpqlMonthOrders = "SELECT DISTINCT o FROM Order o LEFT JOIN FETCH o.table LEFT JOIN FETCH o.user " +
                                     "WHERE o.ngayTao >= :startDate AND o.ngayTao < :endDate " +
                                     "ORDER BY o.ngayTao DESC";
            List<Order> monthOrdersList = em.createQuery(jpqlMonthOrders, Order.class)
                                            .setParameter("startDate", startDate)
                                            .setParameter("endDate", endDate)
                                            .getResultList();

            List<Map<String, Object>> recentTransactions = new ArrayList<>();
            List<Map<String, Object>> monthOrders = new ArrayList<>();

            for (int i = 0; i < monthOrdersList.size(); i++) {
                Order o = monthOrdersList.get(i);
                String formattedTime = o.getNgayTao() != null
                        ? Instant.ofEpochMilli(o.getNgayTao().getTime()).atZone(zone).format(ORDER_TIME_FMT)
                        : "";
                String statusStr = formatStatusLabel(o.getTrangThai());

                if (i < 5) {
                    Map<String, Object> recentMap = new HashMap<>();
                    recentMap.put("id", "HD" + o.getMaHoaDon());
                    recentMap.put("time", formattedTime);
                    recentMap.put("amount", o.getTongTien());
                    recentMap.put("method", "TaiCho".equalsIgnoreCase(o.getLoaiHoaDon()) ? "Tại quán" : "Mang về");
                    recentMap.put("status", statusStr);
                    recentTransactions.add(recentMap);
                }

                boolean isTaiCho = false;
                String methodDisplay = "Mang về";
                if (o.getTable() != null && o.getTable().getTenBan() != null && !o.getTable().getTenBan().trim().isEmpty()) {
                    isTaiCho = true;
                    methodDisplay = o.getTable().getTenBan();
                } else if (o.getLoaiHoaDon() != null && ("TaiCho".equalsIgnoreCase(o.getLoaiHoaDon())
                        || "Tại bàn".equalsIgnoreCase(o.getLoaiHoaDon())
                        || "Tại quán".equalsIgnoreCase(o.getLoaiHoaDon()))) {
                    isTaiCho = true;
                    methodDisplay = "Tại quán";
                }

                Map<String, Object> monthMap = new HashMap<>();
                monthMap.put("id", "HD" + o.getMaHoaDon());
                monthMap.put("time", formattedTime);
                monthMap.put("amount", o.getTongTien());
                monthMap.put("method", methodDisplay);
                monthMap.put("isTaiCho", Boolean.valueOf(isTaiCho));
                monthMap.put("tableName", o.getTable() != null ? o.getTable().getTenBan() : "");
                monthMap.put("staffName", o.getUser() != null ? o.getUser().getHoTen() : "Hệ thống / KH QR");
                monthMap.put("status", statusStr);
                monthOrders.add(monthMap);
            }

            request.setAttribute("recentTransactions", recentTransactions);
            request.setAttribute("monthOrders", monthOrders);
        } catch (Exception ex) {
            LOGGER.log(Level.SEVERE, "Lỗi tải dữ liệu Dashboard Admin", ex);
            response.sendError(HttpServletResponse.SC_INTERNAL_SERVER_ERROR, "Không thể tải dữ liệu bảng điều khiển.");
            return;
        } finally {
            em.close();
        }

        request.getRequestDispatcher("/admin/dashboard.jsp").forward(request, response);
    }

    private String formatStatusLabel(String status) {
        if ("DaThanhToan".equals(status)) return "Đã thanh toán";
        if ("DaHuy".equals(status)) return "Đã hủy";
        if ("DangCheBien".equals(status)) return "Đang chế biến";
        if ("DaGiao".equals(status)) return "Đã giao món";
        return "Chờ thanh toán";
    }
}
