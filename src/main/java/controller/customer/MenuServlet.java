package controller.customer;

import dao.CategoryDao;
import dao.DrinkDao;
import entity.Category;
import entity.Drink;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;
import java.util.List;

/**
 * Servlet hiển thị thực đơn đồ uống cho khách hàng (Không cần đăng nhập).
 */
@WebServlet("/menu")
public class MenuServlet extends HttpServlet {
    private static final long serialVersionUID = 1L;

    private DrinkDao drinkDao;
    private CategoryDao categoryDao;

    @Override
    public void init() throws ServletException {
        drinkDao = new DrinkDao();
        categoryDao = new CategoryDao();
    }

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        
        // Tải danh sách đồ uống đang bán
        List<Drink> drinks = drinkDao.findActive();
        
        // Tải danh sách danh mục để làm bộ lọc
        List<Category> categories = categoryDao.findAll();

        // Tải danh sách bàn của quán
        dao.TableDao tableDao = new dao.TableDao();
        List<entity.Table> tables = tableDao.findAll();

        // Tự động nhận diện bàn ăn từ mã QR (Tham số URL: table, tableId, hoặc qr)
        String tableParam = request.getParameter("table");
        if (tableParam == null) tableParam = request.getParameter("tableId");
        if (tableParam == null) tableParam = request.getParameter("qr");

        if (tableParam != null && !tableParam.trim().isEmpty()) {
            tableParam = tableParam.trim();
            entity.Table matchedTable = null;
            try {
                int tableId = Integer.parseInt(tableParam);
                matchedTable = tableDao.findById(tableId);
            } catch (NumberFormatException e) {
                // Thử tìm theo mã QR Code hoặc Tên bàn
                matchedTable = tableDao.findByQR(tableParam);
                if (matchedTable == null) {
                    matchedTable = tableDao.findByTenBan(tableParam);
                }
            }

            if (matchedTable != null) {
                request.setAttribute("scannedTable", matchedTable);
                request.getSession().setAttribute("sessionTableId", matchedTable.getMaBan());
                request.getSession().setAttribute("sessionTableName", matchedTable.getTenBan());
            }
        }

        request.setAttribute("drinks", drinks);
        request.setAttribute("categories", categories);
        request.setAttribute("tables", tables);

        // Chuyển tiếp tới trang giao diện menu khách hàng (nằm trong thư mục customer)
        request.getRequestDispatcher("/customer/menu.jsp").forward(request, response);
    }

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        doGet(request, response);
    }
}
