<%@ page contentType="text/html;charset=UTF-8" language="java" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fmt" uri="jakarta.tags.fmt" %>

<!-- Nhúng Header dùng chung (Chứa Sidebar Accordion & Mobile Topbar) -->
<jsp:include page="common/header.jsp" />

<div class="container-fluid px-0">
    <!-- Header Dashboard -->
    <div class="row mb-4 align-items-center g-3">
        <div class="col-12 col-md-7">
            <h2 class="page-header-title">Tổng Quan Hoạt Động</h2>
            <p class="page-header-subtitle">Cập nhật thống kê hoạt động kinh doanh của quán nước (Tháng ${displayMonth}).</p>
        </div>
        <div class="col-12 col-md-5 text-md-end">
            <form action="${pageContext.request.contextPath}/admin/dashboard" method="get" class="month-picker-pill d-inline-flex align-items-center gap-2">
                <label for="monthSelect" class="form-label fw-semibold text-muted mb-0 text-nowrap" style="font-size: 0.85rem;">
                    <i class="bi bi-calendar3 me-1"></i>Chọn tháng:
                </label>
                <input type="month" class="form-control form-control-sm"
                       id="monthSelect" name="month" value="${selectedMonth}" onchange="this.form.submit()">
            </form>
        </div>
    </div>

    <!-- Hàng chứa 3 thẻ Chỉ số KPI -->
    <div class="row g-4 mb-4">
        <div class="col-12 col-md-4">
            <div class="stat-card d-flex align-items-center justify-content-between gap-3">
                <div class="min-w-0">
                    <div class="stat-title pe-0">Doanh Thu (Tháng ${displayMonth})</div>
                    <div class="stat-number">
                        <fmt:formatNumber value="${totalRevenue}" type="currency" currencySymbol="đ" maxFractionDigits="0" />
                    </div>
                </div>
                <div class="stat-icon-badge is-emerald" aria-hidden="true">
                    <i class="bi bi-wallet2"></i>
                </div>
            </div>
        </div>

        <div class="col-12 col-md-4">
            <div class="stat-card d-flex align-items-center justify-content-between gap-3">
                <div class="min-w-0">
                    <div class="stat-title pe-0">Đơn Hàng Đã Giao</div>
                    <div class="stat-number">${ordersCount} đơn</div>
                </div>
                <div class="stat-icon-badge is-bronze" aria-hidden="true">
                    <i class="bi bi-bag-check"></i>
                </div>
            </div>
        </div>

        <div class="col-12 col-md-4">
            <div class="stat-card d-flex align-items-center justify-content-between gap-3">
                <div class="min-w-0">
                    <div class="stat-title pe-0">Món Trong Thực Đơn</div>
                    <div class="stat-number">${drinksCount} món</div>
                </div>
                <div class="stat-icon-badge is-emerald" aria-hidden="true">
                    <i class="bi bi-cup-hot"></i>
                </div>
            </div>
        </div>
    </div>

    <!-- Hàng chứa: Nước Bán Chạy Nhất & Nhân Viên Xuất Sắc -->
    <div class="row g-4 mb-4">
        <div class="col-12 col-md-6">
            <div class="custom-card h-100 mb-0">
                <div class="card-title-container">
                    <h3 class="custom-card-title">Nước Bán Chạy Nhất</h3>
                </div>
                <div class="table-responsive">
                    <table class="table custom-table">
                        <thead>
                            <tr>
                                <th>Tên Món</th>
                                <th class="text-end">Đã Bán</th>
                                <th class="text-end">Doanh Thu</th>
                            </tr>
                        </thead>
                        <tbody>
                            <c:choose>
                                <c:when test="${not empty bestSellers}">
                                    <c:forEach var="drink" items="${bestSellers}">
                                        <tr>
                                            <td>
                                                <div class="fw-semibold">${drink.name}</div>
                                                <small class="text-muted">${drink.category}</small>
                                            </td>
                                            <td class="text-end"><strong>${drink.soldCount} ly</strong></td>
                                            <td class="text-end fw-semibold" style="color: var(--primary-color);">
                                                <fmt:formatNumber value="${drink.totalSales}" type="currency" currencySymbol="đ" maxFractionDigits="0" />
                                            </td>
                                        </tr>
                                    </c:forEach>
                                </c:when>
                                <c:otherwise>
                                    <tr>
                                        <td colspan="3" class="p-0">
                                            <div class="empty-state-box">
                                                <i class="bi bi-shop empty-state-icon" aria-hidden="true"></i>
                                                <div>Chưa có dữ liệu bán hàng trong tháng ${displayMonth}</div>
                                            </div>
                                        </td>
                                    </tr>
                                </c:otherwise>
                            </c:choose>
                        </tbody>
                    </table>
                </div>
            </div>
        </div>

        <div class="col-12 col-md-6">
            <div class="custom-card h-100 mb-0">
                <div class="card-title-container">
                    <h3 class="custom-card-title">Nhân Viên Xuất Sắc</h3>
                </div>
                <div class="table-responsive">
                    <table class="table custom-table">
                        <thead>
                            <tr>
                                <th>Nhân Viên</th>
                                <th class="text-end">Số Đơn</th>
                                <th class="text-end">Hiệu Suất</th>
                            </tr>
                        </thead>
                        <tbody>
                            <c:choose>
                                <c:when test="${not empty topEmployees}">
                                    <c:forEach var="emp" items="${topEmployees}">
                                        <tr>
                                            <td>
                                                <div class="d-flex align-items-center">
                                                    <img src="${emp.avatar}" class="avatar-table" alt="${emp.name}"
                                                         onerror="this.onerror=null; this.src='https://images.unsplash.com/photo-1535713875002-d1d0cf377fde?w=100';">
                                                    <div>
                                                        <div class="fw-semibold">${emp.name}</div>
                                                        <small class="text-muted">${emp.role}</small>
                                                    </div>
                                                </div>
                                            </td>
                                            <td class="text-end"><strong>${emp.orders}</strong></td>
                                            <td class="text-end fw-semibold" style="color: var(--primary-color);">
                                                <fmt:formatNumber value="${emp.sales}" type="currency" currencySymbol="đ" maxFractionDigits="0" />
                                            </td>
                                        </tr>
                                    </c:forEach>
                                </c:when>
                                <c:otherwise>
                                    <tr>
                                        <td colspan="3" class="p-0">
                                            <div class="empty-state-box">
                                                <i class="bi bi-person-check empty-state-icon" aria-hidden="true"></i>
                                                <div>Chưa có dữ liệu nhân viên trong tháng ${displayMonth}</div>
                                            </div>
                                        </td>
                                    </tr>
                                </c:otherwise>
                            </c:choose>
                        </tbody>
                    </table>
                </div>
            </div>
        </div>
    </div>

    <!-- Hàng chứa: Giao Dịch Gần Đây -->
    <div class="row g-4">
        <div class="col-12">
            <div class="custom-card mb-0">
                <div class="card-title-container flex-wrap gap-2">
                    <div class="d-flex align-items-center gap-2 flex-wrap">
                        <h3 class="custom-card-title">Giao Dịch Gần Đây</h3>
                        <span class="badge rounded-pill px-3 py-1 fw-semibold" style="background-color: var(--bg-canvas); color: var(--text-muted); border: 1px solid var(--border-hairline);">
                            Tháng ${displayMonth}
                        </span>
                    </div>
                    <div class="d-flex align-items-center gap-2 flex-wrap">
                        <button type="button" class="btn btn-sm btn-brand-primary" data-bs-toggle="modal" data-bs-target="#allMonthOrdersModal">
                            <i class="bi bi-window-stack me-1"></i>Xem tất cả đơn (${monthOrders != null ? monthOrders.size() : 0})
                        </button>
                        <a href="${pageContext.request.contextPath}/admin/invoices" class="btn btn-sm btn-brand-outline">
                            <i class="bi bi-receipt me-1"></i>Quản lý hóa đơn
                        </a>
                    </div>
                </div>

                <div class="table-responsive">
                    <table class="table custom-table align-middle">
                        <thead>
                            <tr>
                                <th>Mã Hóa Đơn</th>
                                <th>Thời Gian</th>
                                <th>Số Tiền</th>
                                <th>Phương Thức</th>
                                <th class="text-end">Trạng Thái</th>
                            </tr>
                        </thead>
                        <tbody>
                            <c:choose>
                                <c:when test="${not empty recentTransactions}">
                                    <c:forEach var="tx" items="${recentTransactions}">
                                        <tr>
                                            <td><strong style="color: var(--text-dark);">${tx.id}</strong></td>
                                            <td class="text-muted">${tx.time}</td>
                                            <td class="fw-bold" style="color: var(--text-dark);">
                                                <fmt:formatNumber value="${tx.amount}" type="currency" currencySymbol="đ" maxFractionDigits="0" />
                                            </td>
                                            <td>
                                                <c:choose>
                                                    <c:when test="${tx.method == 'Ví MoMo'}"><span class="badge bg-danger-subtle text-danger" style="font-size: 0.8rem;">MoMo</span></c:when>
                                                    <c:when test="${tx.method == 'Ví VNPAY'}"><span class="badge bg-primary-subtle text-primary" style="font-size: 0.8rem;">VNPAY</span></c:when>
                                                    <c:when test="${tx.method == 'ChuyenKhoan'}"><span class="badge bg-info-subtle text-info" style="font-size: 0.8rem;">Chuyển khoản</span></c:when>
                                                    <c:otherwise><span class="text-dark fw-medium">Tiền mặt</span></c:otherwise>
                                                </c:choose>
                                            </td>
                                            <td class="text-end">
                                                <c:choose>
                                                    <c:when test="${tx.status == 'Đã hủy'}">
                                                        <span class="badge-status status-dahuy">Đã hủy</span>
                                                    </c:when>
                                                    <c:when test="${tx.status == 'Đã thanh toán'}">
                                                        <span class="badge-status status-dathanhtoan">Đã thanh toán</span>
                                                    </c:when>
                                                    <c:when test="${tx.status == 'Đang chế biến'}">
                                                        <span class="badge-status status-dangchebien">Đang chế biến</span>
                                                    </c:when>
                                                    <c:when test="${tx.status == 'Đã giao món'}">
                                                        <span class="badge-status status-dagiao">Đã giao món</span>
                                                    </c:when>
                                                    <c:otherwise>
                                                        <span class="badge-status status-chothanhtoan">${tx.status}</span>
                                                    </c:otherwise>
                                                </c:choose>
                                            </td>
                                        </tr>
                                    </c:forEach>
                                </c:when>
                                <c:otherwise>
                                    <tr>
                                        <td colspan="5" class="p-0">
                                            <div class="empty-state-box">
                                                <i class="bi bi-inbox empty-state-icon" aria-hidden="true"></i>
                                                <div>Chưa phát sinh giao dịch nào trong tháng ${displayMonth}</div>
                                            </div>
                                        </td>
                                    </tr>
                                </c:otherwise>
                            </c:choose>
                        </tbody>
                    </table>
                </div>
            </div>
        </div>
    </div>
</div>

<!-- MODAL POP-UP: HIỂN THỊ TOÀN BỘ ĐƠN HÀNG TRONG HỆ THỐNG -->
<div class="modal fade" id="allMonthOrdersModal" tabindex="-1" aria-labelledby="allMonthOrdersModalLabel" aria-hidden="true">
    <div class="modal-dialog modal-xl modal-dialog-centered modal-dialog-scrollable">
        <div class="modal-content border-0 shadow-lg" style="border-radius: 16px; overflow: hidden;">
            <div class="modal-header text-white py-3" style="background-color: var(--sidebar-bg); border-bottom: 2px solid var(--accent-bronze);">
                <h5 class="modal-title fw-bold text-white" id="allMonthOrdersModalLabel">
                    <i class="bi bi-receipt-cutoff me-2" style="color: var(--accent-bronze);"></i>Danh Sách Tất Cả Đơn Hàng (${monthOrders != null ? monthOrders.size() : 0} đơn)
                </h5>
                <button type="button" class="btn-close btn-close-white" data-bs-dismiss="modal" aria-label="Đóng"></button>
            </div>
            <div class="modal-body p-0">
                <div class="p-3 bg-light border-bottom d-flex flex-wrap justify-content-between align-items-center gap-2">
                    <span class="text-secondary small fw-semibold">
                        <i class="bi bi-info-circle me-1" style="color: var(--primary-color);"></i>Danh sách hiển thị kèm Nhân viên phụ trách. Bạn có thể cuộn xuống để xem toàn bộ.
                    </span>
                    <div class="input-group input-group-sm" style="max-width: 280px;">
                        <span class="input-group-text bg-white border-end-0"><i class="bi bi-search text-muted"></i></span>
                        <input type="text" id="modalOrderSearchInput" class="form-control border-start-0 ps-0" placeholder="Lọc Mã HD, Nhân viên..." onkeyup="filterModalOrders()">
                    </div>
                </div>

                <div class="table-responsive" style="max-height: 480px; overflow-y: auto;">
                    <table class="table custom-table table-hover align-middle mb-0" id="modalOrdersTable">
                        <thead class="sticky-top" style="z-index: 2;">
                            <tr>
                                <th>Mã Hóa Đơn</th>
                                <th>Thời Gian</th>
                                <th>Hình Thức</th>
                                <th>Nhân Viên Phụ Trách</th>
                                <th>Tổng Tiền</th>
                                <th>Trạng Thái</th>
                            </tr>
                        </thead>
                        <tbody>
                            <c:forEach var="order" items="${monthOrders}">
                                <tr>
                                    <td><strong style="color: var(--primary-color);">${order.id}</strong></td>
                                    <td class="small text-secondary fw-medium">${order.time}</td>
                                    <td>
                                        <c:choose>
                                            <c:when test="${order.isTaiCho || order['isTaiCho'] || order.method != 'Mang về'}">
                                                <span class="badge bg-info-subtle text-info border border-info-subtle px-2 py-1" style="font-size: 0.82rem;"><i class="bi bi-shop me-1"></i>${order.method == 'Tại bàn' ? 'Tại quán' : order.method}</span>
                                            </c:when>
                                            <c:otherwise>
                                                <span class="badge bg-secondary-subtle text-dark border border-secondary-subtle px-2 py-1" style="font-size: 0.82rem;"><i class="bi bi-bag-check me-1"></i>Mang về</span>
                                            </c:otherwise>
                                        </c:choose>
                                    </td>
                                    <td>
                                        <div class="d-flex align-items-center gap-2">
                                            <div class="rounded-circle d-flex align-items-center justify-content-center" style="width: 32px; height: 32px; font-size: 0.85rem; background: rgba(181, 131, 90, 0.16); color: var(--text-dark);">
                                                <i class="bi bi-person-badge-fill" style="color: var(--accent-bronze);"></i>
                                            </div>
                                            <span class="fw-bold text-dark" style="font-size: 0.9rem;">${order.staffName}</span>
                                        </div>
                                    </td>
                                    <td class="fw-bold text-dark fs-6">
                                        <fmt:formatNumber value="${order.amount}" type="currency" currencySymbol="đ" maxFractionDigits="0" />
                                    </td>
                                    <td>
                                        <c:choose>
                                            <c:when test="${order.status == 'Đã hủy'}">
                                                <span class="badge-status status-dahuy"><i class="bi bi-x-circle-fill me-1"></i>Đã hủy</span>
                                            </c:when>
                                            <c:when test="${order.status == 'Đã thanh toán'}">
                                                <span class="badge-status status-dathanhtoan"><i class="bi bi-check-circle-fill me-1"></i>Đã thanh toán</span>
                                            </c:when>
                                            <c:when test="${order.status == 'Đang chế biến'}">
                                                <span class="badge-status status-dangchebien"><i class="bi bi-cup-hot-fill me-1"></i>Đang chế biến</span>
                                            </c:when>
                                            <c:when test="${order.status == 'Đã giao món'}">
                                                <span class="badge-status status-dagiao"><i class="bi bi-send-check-fill me-1"></i>Đã giao món</span>
                                            </c:when>
                                            <c:otherwise>
                                                <span class="badge-status status-chothanhtoan"><i class="bi bi-clock-history me-1"></i>${order.status}</span>
                                            </c:otherwise>
                                        </c:choose>
                                    </td>
                                </tr>
                            </c:forEach>
                            <c:if test="${empty monthOrders}">
                                <tr>
                                    <td colspan="6" class="p-0">
                                        <div class="empty-state-box">
                                            <i class="bi bi-inbox empty-state-icon" aria-hidden="true"></i>
                                            <div>Chưa có đơn hàng nào trong tháng này</div>
                                        </div>
                                    </td>
                                </tr>
                            </c:if>
                        </tbody>
                    </table>
                </div>
            </div>
            <div class="modal-footer bg-light py-2">
                <button type="button" class="btn btn-brand-outline px-4" data-bs-dismiss="modal">
                    <i class="bi bi-x-lg me-1"></i>Đóng
                </button>
            </div>
        </div>
    </div>
</div>

<script>
    function filterModalOrders() {
        const input = document.getElementById('modalOrderSearchInput');
        if (!input) return;
        const filter = input.value.toLowerCase();
        const table = document.getElementById('modalOrdersTable');
        if (!table) return;
        const tr = table.getElementsByTagName('tr');

        for (let i = 1; i < tr.length; i++) {
            const row = tr[i];
            if (row.getElementsByTagName('td').length > 0) {
                const textContent = row.textContent || row.innerText;
                row.style.display = textContent.toLowerCase().indexOf(filter) > -1 ? '' : 'none';
            }
        }
    }
</script>

<!-- Nhúng Footer dùng chung -->
<jsp:include page="common/footer.jsp" />
