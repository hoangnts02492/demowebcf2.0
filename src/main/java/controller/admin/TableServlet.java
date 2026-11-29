package controller.admin;

import dao.TableDao;
import entity.Table;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;
import java.util.List;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Servlet xử lý các chức năng Quản lý Bàn ăn (CRUD: Thêm, Sửa, Xóa, Danh sách & Thống kê số lượng bàn).
 */
@WebServlet("/admin/tables")
public class TableServlet extends HttpServlet {
    private static final long serialVersionUID = 1L;
    private static final Logger LOGGER = Logger.getLogger(TableServlet.class.getName());

    private TableDao tableDao;

    @Override
    public void init() throws ServletException {
        tableDao = new TableDao();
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
            if ("qr".equals(view) && "list".equals(action)) {
                loadTablesAndStats(request);
                request.getRequestDispatcher("/admin/tables-qr.jsp").forward(request, response);
                return;
            }

            switch (action) {
                case "edit":
                    showEditForm(request, response);
                    break;
                case "delete":
                    deleteTable(request, response);
                    break;
                case "list":
                default:
                    listTables(request, response);
                    break;
            }
        } catch (Exception ex) {
            LOGGER.log(Level.SEVERE, "Lỗi xử lý GET /admin/tables", ex);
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
                    insertTable(request, response);
                    break;
                case "update":
                    updateTable(request, response);
                    break;
                default:
                    listTables(request, response);
                    break;
            }
        } catch (Exception ex) {
            LOGGER.log(Level.SEVERE, "Lỗi xử lý POST /admin/tables", ex);
            response.sendError(HttpServletResponse.SC_INTERNAL_SERVER_ERROR, "Đã xảy ra lỗi hệ thống.");
        }
    }

    // Nạp danh sách bàn & thống kê trạng thái vào request
    private void loadTablesAndStats(HttpServletRequest request) {
        List<Table> tables = tableDao.findAll();

        long occupiedCount = 0;
        long reservedCount = 0;
        long maintenanceCount = 0;
        long emptyCount = 0;

        for (Table t : tables) {
            String status = t.getTrangThai();
            if ("CoKhach".equalsIgnoreCase(status)) {
                occupiedCount++;
            } else if ("DatTruoc".equalsIgnoreCase(status)) {
                reservedCount++;
            } else if ("BaoTri".equalsIgnoreCase(status)) {
                maintenanceCount++;
            } else {
                emptyCount++;
            }
        }

        request.setAttribute("tables", tables);
        request.setAttribute("totalTables", (long) tables.size());
        request.setAttribute("emptyCount", emptyCount);
        request.setAttribute("occupiedCount", occupiedCount);
        request.setAttribute("reservedCount", reservedCount);
        request.setAttribute("maintenanceCount", maintenanceCount);
    }

    // Hiển thị danh sách bàn & thống kê số lượng
    private void listTables(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        loadTablesAndStats(request);
        request.getRequestDispatcher("/admin/tables.jsp").forward(request, response);
    }

    // Đổ dữ liệu bàn cần sửa lên Form
    private void showEditForm(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        Integer id = parseIntSafe(request.getParameter("id"));
        if (id == null) {
            response.sendRedirect(request.getContextPath() + "/admin/tables");
            return;
        }

        Table existingTable = tableDao.findById(id);
        if (existingTable == null) {
            response.sendRedirect(request.getContextPath() + "/admin/tables");
            return;
        }

        request.setAttribute("selectedTable", existingTable);
        request.setAttribute("isEdit", true);
        listTables(request, response);
    }

    // Thêm mới bàn ăn
    private void insertTable(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        String tenBan = trimOrNull(request.getParameter("tenBan"));
        String maCodeQR = trimOrNull(request.getParameter("maCodeQR"));
        String trangThai = trimOrNull(request.getParameter("trangThai"));
        if (trangThai == null || trangThai.isEmpty()) trangThai = "Trong";

        String validationError = validateTableInput(tenBan, maCodeQR, null);
        if (validationError != null) {
            request.setAttribute("errorMessage", validationError);
            request.setAttribute("selectedTable", new Table(tenBan, maCodeQR, trangThai));
            listTables(request, response);
            return;
        }

        Table newTable = new Table(tenBan, maCodeQR, trangThai);
        try {
            tableDao.create(newTable);

            // Tự động sinh mã TABLE_XX chuẩn nếu người dùng để trống
            if (maCodeQR == null || maCodeQR.isEmpty()) {
                newTable.setMaCodeQR(String.format("TABLE_%02d", newTable.getMaBan()));
                tableDao.update(newTable);
            }

            request.getSession().setAttribute("tableSuccess", "Thêm bàn '" + tenBan + "' thành công!");
            response.sendRedirect(request.getContextPath() + "/admin/tables");
        } catch (Exception ex) {
            LOGGER.log(Level.SEVERE, "Lỗi thêm mới bàn ăn", ex);
            request.setAttribute("errorMessage", "Không thể thêm bàn mới. Vui lòng thử lại.");
            request.setAttribute("selectedTable", newTable);
            listTables(request, response);
        }
    }

    // Cập nhật thông tin bàn ăn
    private void updateTable(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        Integer id = parseIntSafe(request.getParameter("id"));
        if (id == null) {
            response.sendRedirect(request.getContextPath() + "/admin/tables");
            return;
        }

        Table table = tableDao.findById(id);
        if (table == null) {
            response.sendRedirect(request.getContextPath() + "/admin/tables");
            return;
        }

        String tenBan = trimOrNull(request.getParameter("tenBan"));
        String maCodeQR = trimOrNull(request.getParameter("maCodeQR"));
        String trangThai = trimOrNull(request.getParameter("trangThai"));
        if (trangThai == null || trangThai.isEmpty()) trangThai = "Trong";

        String validationError = validateTableInput(tenBan, maCodeQR, id);
        if (validationError != null) {
            table.setTenBan(tenBan);
            table.setMaCodeQR(maCodeQR);
            table.setTrangThai(trangThai);
            request.setAttribute("errorMessage", validationError);
            request.setAttribute("selectedTable", table);
            request.setAttribute("isEdit", true);
            listTables(request, response);
            return;
        }

        if (maCodeQR == null || maCodeQR.isEmpty()) {
            maCodeQR = "TABLE_" + id;
        }

        table.setTenBan(tenBan);
        table.setMaCodeQR(maCodeQR);
        table.setTrangThai(trangThai);

        try {
            tableDao.update(table);
            request.getSession().setAttribute("tableSuccess", "Cập nhật thông tin '" + tenBan + "' thành công!");
            response.sendRedirect(request.getContextPath() + "/admin/tables");
        } catch (Exception ex) {
            LOGGER.log(Level.SEVERE, "Lỗi cập nhật bàn id=" + id, ex);
            request.setAttribute("errorMessage", "Không thể cập nhật thông tin bàn. Vui lòng thử lại.");
            request.setAttribute("selectedTable", table);
            request.setAttribute("isEdit", true);
            listTables(request, response);
        }
    }

    // Xóa bàn ăn
    private void deleteTable(HttpServletRequest request, HttpServletResponse response)
            throws IOException {
        Integer id = parseIntSafe(request.getParameter("id"));
        if (id == null) {
            response.sendRedirect(request.getContextPath() + "/admin/tables");
            return;
        }

        try {
            tableDao.delete(id);
            request.getSession().setAttribute("tableSuccess", "Đã xóa bàn thành công!");
        } catch (Exception ex) {
            LOGGER.log(Level.WARNING, "Không thể xóa bàn id=" + id, ex);
            request.getSession().setAttribute("tableError", "Không thể xóa bàn này vì đã có lịch sử hóa đơn đặt món liên quan!");
        }
        response.sendRedirect(request.getContextPath() + "/admin/tables");
    }

    // Helper kiểm tra trùng tên bàn và mã QR dùng chung cho thêm mới & cập nhật
    private String validateTableInput(String tenBan, String maCodeQR, Integer excludeId) {
        if (tenBan == null || tenBan.isEmpty()) {
            return "Tên bàn không được để trống!";
        }
        Table checkName = tableDao.findByTenBan(tenBan);
        if (checkName != null && (excludeId == null || checkName.getMaBan() != excludeId)) {
            return "Tên bàn '" + tenBan + "' đã tồn tại! Vui lòng chọn tên bàn khác.";
        }
        if (maCodeQR != null && !maCodeQR.isEmpty()) {
            Table checkQR = tableDao.findByQR(maCodeQR);
            if (checkQR != null && (excludeId == null || checkQR.getMaBan() != excludeId)) {
                return "Mã QR Code '" + maCodeQR + "' đã được gán cho bàn khác!";
            }
        }
        return null;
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
