package controller.admin;

import jakarta.persistence.EntityManager;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import utils.JpaUtils;

import java.io.IOException;
import java.time.Instant;
import java.time.LocalDate;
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
 * Servlet xử lý thống kê báo cáo doanh thu theo khoảng thời gian.
 */
@WebServlet("/admin/revenue")
public class RevenueReportServlet extends HttpServlet {
    private static final long serialVersionUID = 1L;
    private static final Logger LOGGER = Logger.getLogger(RevenueReportServlet.class.getName());

    private static final DateTimeFormatter PARAM_FMT = DateTimeFormatter.ofPattern("yyyy-MM-dd");
    private static final DateTimeFormatter DISPLAY_FMT = DateTimeFormatter.ofPattern("dd/MM/yyyy");

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {

        ZoneId zone = ZoneId.systemDefault();
        LocalDate today = LocalDate.now(zone);
        LocalDate startLocal = parseLocalDate(request.getParameter("startDate"), today.withDayOfMonth(1));
        LocalDate endLocal = parseLocalDate(request.getParameter("endDate"), today);
        if (endLocal.isBefore(startLocal)) {
            endLocal = startLocal;
        }

        Date startDate = Date.from(startLocal.atStartOfDay(zone).toInstant());
        Date endDate = Date.from(endLocal.plusDays(1).atStartOfDay(zone).toInstant().minusMillis(1));
        String startStr = startLocal.format(PARAM_FMT);
        String endStr = endLocal.format(PARAM_FMT);

        EntityManager em = JpaUtils.getEntityManager();
        try {
            // 1. Thống kê KPI tổng quan: Doanh thu & Tổng số đơn hàng
            String jpqlKpis = "SELECT COALESCE(SUM(o.tongTien), 0.0), COUNT(o) FROM Order o " +
                              "WHERE o.trangThai = 'DaThanhToan' " +
                              "AND o.ngayTao >= :startDate AND o.ngayTao <= :endDate";
            Object[] kpis = em.createQuery(jpqlKpis, Object[].class)
                              .setParameter("startDate", startDate)
                              .setParameter("endDate", endDate)
                              .getSingleResult();

            double totalRevenue = kpis[0] != null ? ((Number) kpis[0]).doubleValue() : 0.0;
            long totalOrders = kpis[1] != null ? ((Number) kpis[1]).longValue() : 0L;
            double aov = totalOrders > 0 ? totalRevenue / totalOrders : 0.0;

            request.setAttribute("totalRevenue", totalRevenue);
            request.setAttribute("totalOrders", totalOrders);
            request.setAttribute("aov", aov);

            // 2. Thống kê Doanh thu & Số đơn theo Ngày (cho biểu đồ đường & bảng chi tiết)
            String jpqlDaily = "SELECT CAST(o.ngayTao AS date), SUM(o.tongTien), COUNT(o) FROM Order o " +
                               "WHERE o.trangThai = 'DaThanhToan' " +
                               "AND o.ngayTao >= :startDate AND o.ngayTao <= :endDate " +
                               "GROUP BY CAST(o.ngayTao AS date) " +
                               "ORDER BY CAST(o.ngayTao AS date) ASC";
            List<Object[]> dailyRaw = em.createQuery(jpqlDaily, Object[].class)
                                        .setParameter("startDate", startDate)
                                        .setParameter("endDate", endDate)
                                        .getResultList();

            List<String> chartLabels = new ArrayList<>();
            List<Double> chartData = new ArrayList<>();
            List<Map<String, Object>> dailyStats = new ArrayList<>();

            for (Object[] row : dailyRaw) {
                String label = formatDailyLabel(row[0], zone);
                double revenue = row[1] != null ? ((Number) row[1]).doubleValue() : 0.0;
                long orders = row[2] != null ? ((Number) row[2]).longValue() : 0L;

                chartLabels.add(label);
                chartData.add(revenue);

                Map<String, Object> map = new HashMap<>();
                map.put("date", label);
                map.put("revenue", revenue);
                map.put("orders", orders);
                map.put("aov", orders > 0 ? revenue / orders : 0.0);
                dailyStats.add(map);
            }

            request.setAttribute("chartLabels", chartLabels);
            request.setAttribute("chartData", chartData);
            request.setAttribute("dailyStats", dailyStats);

            // 3. Thống kê số lượng nước bán chạy (cho biểu đồ doughnut)
            List<String> drinkLabels = new ArrayList<>();
            List<Long> drinkQuantities = new ArrayList<>();
            List<Double> drinkRevenues = new ArrayList<>();

            try {
                String jpqlDrinks = "SELECT COALESCE(d.tenSanPham, 'Khác'), SUM(od.soLuong), SUM(od.soLuong * od.donGia) " +
                                    "FROM OrderDetail od LEFT JOIN od.drink d " +
                                    "WHERE od.order.trangThai = 'DaThanhToan' " +
                                    "AND od.order.ngayTao >= :startDate AND od.order.ngayTao <= :endDate " +
                                    "GROUP BY COALESCE(d.tenSanPham, 'Khác') " +
                                    "ORDER BY SUM(od.soLuong) DESC";
                List<Object[]> drinkRaw = em.createQuery(jpqlDrinks, Object[].class)
                                            .setParameter("startDate", startDate)
                                            .setParameter("endDate", endDate)
                                            .getResultList();

                for (Object[] row : drinkRaw) {
                    drinkLabels.add((String) row[0]);
                    Number qty = (Number) row[1];
                    drinkQuantities.add(qty != null ? qty.longValue() : 0L);
                    Number rev = (Number) row[2];
                    drinkRevenues.add(rev != null ? rev.doubleValue() : 0.0);
                }
            } catch (Exception ex) {
                LOGGER.log(Level.SEVERE, "Lỗi khi truy vấn thống kê món nước", ex);
            }

            request.setAttribute("drinkLabels", drinkLabels);
            request.setAttribute("drinkQuantities", drinkQuantities);
            request.setAttribute("drinkRevenues", drinkRevenues);
            // Giữ lại catLabels và catData để tương thích ngược với trang JSP cũ
            request.setAttribute("catLabels", drinkLabels);
            request.setAttribute("catData", drinkQuantities);

            request.setAttribute("startDateStr", startStr);
            request.setAttribute("endDateStr", endStr);
        } catch (Exception ex) {
            LOGGER.log(Level.SEVERE, "Lỗi tải báo cáo doanh thu", ex);
            response.sendError(HttpServletResponse.SC_INTERNAL_SERVER_ERROR, "Không thể tải báo cáo doanh thu.");
            return;
        } finally {
            em.close();
        }

        request.getRequestDispatcher("/admin/revenue.jsp").forward(request, response);
    }

    private static LocalDate parseLocalDate(String raw, LocalDate fallback) {
        if (raw != null && !raw.trim().isEmpty()) {
            try {
                return LocalDate.parse(raw.trim(), PARAM_FMT);
            } catch (DateTimeParseException ignored) {
                // Giữ ngày mặc định khi tham số ngày không hợp lệ
            }
        }
        return fallback;
    }

    private static String formatDailyLabel(Object rawDate, ZoneId zone) {
        if (rawDate instanceof LocalDate) {
            return ((LocalDate) rawDate).format(DISPLAY_FMT);
        }
        if (rawDate instanceof java.sql.Date) {
            return ((java.sql.Date) rawDate).toLocalDate().format(DISPLAY_FMT);
        }
        if (rawDate instanceof Date) {
            return Instant.ofEpochMilli(((Date) rawDate).getTime()).atZone(zone).toLocalDate().format(DISPLAY_FMT);
        }
        return "";
    }
}
