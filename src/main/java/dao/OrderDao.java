package dao;

import entity.Order;
import jakarta.persistence.EntityManager;
import jakarta.persistence.EntityTransaction;
import jakarta.persistence.TypedQuery;
import utils.JpaUtils;
import java.util.Date;
import java.util.List;

/**
 * Lớp DAO thực hiện các thao tác trên bảng HoaDon (Order).
 * Tối ưu hóa truy vấn CSDL, loại bỏ hoàn toàn vấn đề N+1 Query.
 */
public class OrderDao {

    /**
     * Nạp trước (batch fetch) chi tiết đơn hàng và thông tin món uống cho danh sách đơn hàng.
     * Giải quyết triệt để vấn đề N+1 Query bằng cách chỉ dùng 1 truy vấn bổ sung duy nhất.
     */
    private void fetchDetailsForOrders(EntityManager em, List<Order> list) {
        if (list != null && !list.isEmpty()) {
            em.createQuery("SELECT DISTINCT o FROM Order o " +
                           "LEFT JOIN FETCH o.orderDetails d " +
                           "LEFT JOIN FETCH d.drink " +
                           "WHERE o IN :orders", Order.class)
              .setParameter("orders", list)
              .getResultList();
        }
    }

    /**
     * Lưu đơn hàng mới vào cơ sở dữ liệu.
     */
    public Order create(Order order) {
        EntityManager em = JpaUtils.getEntityManager();
        EntityTransaction tx = em.getTransaction();
        try {
            tx.begin();
            em.persist(order);
            tx.commit();
            return order;
        } catch (Exception e) {
            if (tx != null && tx.isActive()) {
                tx.rollback();
            }
            throw new RuntimeException("Lỗi khi tạo đơn hàng: " + e.getMessage(), e);
        } finally {
            em.close();
        }
    }

    /**
     * Tìm đơn hàng theo ID và nạp trước tất cả thông tin liên quan.
     */
    public Order findById(int id) {
        EntityManager em = JpaUtils.getEntityManager();
        try {
            String jpql = "SELECT DISTINCT o FROM Order o " +
                          "LEFT JOIN FETCH o.table " +
                          "LEFT JOIN FETCH o.customer " +
                          "LEFT JOIN FETCH o.user " +
                          "WHERE o.maHoaDon = :id";
            TypedQuery<Order> query = em.createQuery(jpql, Order.class);
            query.setParameter("id", id);
            List<Order> list = query.getResultList();
            if (!list.isEmpty()) {
                Order order = list.get(0);
                fetchDetailsForOrders(em, list);
                return order;
            }
            return null;
        } finally {
            em.close();
        }
    }

    /**
     * Lấy các đơn hàng đang hoạt động (chưa hoàn thành / chưa hủy).
     */
    public List<Order> findActiveOrders() {
        EntityManager em = JpaUtils.getEntityManager();
        try {
            String jpql = "SELECT DISTINCT o FROM Order o " +
                          "LEFT JOIN FETCH o.table " +
                          "LEFT JOIN FETCH o.customer " +
                          "LEFT JOIN FETCH o.user " +
                          "WHERE o.trangThai NOT IN ('DaThanhToan', 'DaHuy') " +
                          "ORDER BY o.ngayTao DESC";
            TypedQuery<Order> query = em.createQuery(jpql, Order.class);
            List<Order> list = query.getResultList();
            fetchDetailsForOrders(em, list);
            return list;
        } finally {
            em.close();
        }
    }

    /**
     * Lấy các đơn hàng chờ thanh toán (ChoThanhToan + DaGiao).
     */
    public List<Order> findPendingPaymentOrders() {
        EntityManager em = JpaUtils.getEntityManager();
        try {
            String jpql = "SELECT DISTINCT o FROM Order o " +
                          "LEFT JOIN FETCH o.table " +
                          "LEFT JOIN FETCH o.customer " +
                          "LEFT JOIN FETCH o.user " +
                          "WHERE o.trangThai IN ('ChoThanhToan', 'DaGiao') " +
                          "ORDER BY o.ngayTao DESC";
            TypedQuery<Order> query = em.createQuery(jpql, Order.class);
            List<Order> list = query.getResultList();
            fetchDetailsForOrders(em, list);
            return list;
        } finally {
            em.close();
        }
    }

    /**
     * Lấy danh sách đơn hàng theo trạng thái cụ thể có giới hạn số lượng.
     */
    public List<Order> findByStatus(String status, int maxResults) {
        EntityManager em = JpaUtils.getEntityManager();
        try {
            String jpql = "SELECT DISTINCT o FROM Order o " +
                          "LEFT JOIN FETCH o.table " +
                          "LEFT JOIN FETCH o.customer " +
                          "LEFT JOIN FETCH o.user " +
                          "WHERE o.trangThai = :status " +
                          "ORDER BY o.ngayTao DESC";
            TypedQuery<Order> query = em.createQuery(jpql, Order.class);
            query.setParameter("status", status);
            if (maxResults > 0) {
                query.setMaxResults(maxResults);
            }
            List<Order> list = query.getResultList();
            fetchDetailsForOrders(em, list);
            return list;
        } finally {
            em.close();
        }
    }

    public List<Order> findByStatus(String status) {
        return findByStatus(status, 100);
    }

    /**
     * Lấy danh sách đơn hàng trong khoảng thời gian và lọc theo trạng thái nếu có.
     */
    public List<Order> findByDateRange(Date startDate, Date endDate, String status) {
        EntityManager em = JpaUtils.getEntityManager();
        try {
            StringBuilder sb = new StringBuilder("SELECT DISTINCT o FROM Order o ");
            sb.append("LEFT JOIN FETCH o.table ");
            sb.append("LEFT JOIN FETCH o.customer ");
            sb.append("LEFT JOIN FETCH o.user ");
            sb.append("WHERE 1=1 ");

            if (startDate != null) {
                sb.append("AND o.ngayTao >= :startDate ");
            }
            if (endDate != null) {
                sb.append("AND o.ngayTao <= :endDate ");
            }
            if (status != null && !status.trim().isEmpty() && !"All".equalsIgnoreCase(status)) {
                sb.append("AND o.trangThai = :status ");
            }
            sb.append("ORDER BY o.ngayTao DESC");

            TypedQuery<Order> query = em.createQuery(sb.toString(), Order.class);
            if (startDate != null) {
                query.setParameter("startDate", startDate);
            }
            if (endDate != null) {
                query.setParameter("endDate", endDate);
            }
            if (status != null && !status.trim().isEmpty() && !"All".equalsIgnoreCase(status)) {
                query.setParameter("status", status);
            }

            List<Order> list = query.getResultList();
            fetchDetailsForOrders(em, list);
            return list;
        } finally {
            em.close();
        }
    }

    /**
     * Lấy toàn bộ danh sách đơn hàng với giới hạn số lượng mới nhất.
     */
    public List<Order> findAll(int maxResults) {
        EntityManager em = JpaUtils.getEntityManager();
        try {
            String jpql = "SELECT DISTINCT o FROM Order o " +
                          "LEFT JOIN FETCH o.table " +
                          "LEFT JOIN FETCH o.customer " +
                          "LEFT JOIN FETCH o.user " +
                          "ORDER BY o.ngayTao DESC";
            TypedQuery<Order> query = em.createQuery(jpql, Order.class);
            if (maxResults > 0) {
                query.setMaxResults(maxResults);
            }
            List<Order> list = query.getResultList();
            fetchDetailsForOrders(em, list);
            return list;
        } finally {
            em.close();
        }
    }

    /**
     * Mặc định lấy 100 đơn hàng mới nhất để đảm bảo hiệu năng.
     */
    public List<Order> findAll() {
        return findAll(100);
    }

    /**
     * Cập nhật thông tin đơn hàng vào cơ sở dữ liệu.
     */
    public Order update(Order order) {
        EntityManager em = JpaUtils.getEntityManager();
        EntityTransaction tx = em.getTransaction();
        try {
            tx.begin();
            Order mergedOrder = em.merge(order);
            tx.commit();
            return mergedOrder;
        } catch (Exception e) {
            if (tx != null && tx.isActive()) {
                tx.rollback();
            }
            throw new RuntimeException("Lỗi khi cập nhật đơn hàng: " + e.getMessage(), e);
        } finally {
            em.close();
        }
    }

    /**
     * Xóa đơn hàng theo mã định danh.
     */
    public void delete(int id) {
        EntityManager em = JpaUtils.getEntityManager();
        EntityTransaction tx = em.getTransaction();
        try {
            tx.begin();
            Order order = em.find(Order.class, id);
            if (order != null) {
                em.remove(order);
            }
            tx.commit();
        } catch (Exception e) {
            if (tx != null && tx.isActive()) {
                tx.rollback();
            }
            throw new RuntimeException("Lỗi khi xóa đơn hàng: " + e.getMessage(), e);
        } finally {
            em.close();
        }
    }
}
