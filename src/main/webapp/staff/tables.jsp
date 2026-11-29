<%@ page contentType="text/html;charset=UTF-8" language="java" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>

<jsp:include page="common/staff-header.jsp" />

<div class="mb-4">
    <h1 class="fw-bold mb-1" style="font-size: 1.75rem; color: var(--text-dark);">Sơ Đồ Bàn Ăn</h1>
    <p class="mb-0" style="color: var(--text-muted);">Quản lý và cập nhật nhanh trạng thái các bàn nước (Trống / Đang có khách / Bảo trì).</p>
</div>

<!-- Hiển thị thông báo thành công hoặc lỗi -->
<c:if test="${not empty sessionScope.tableSuccess}">
    <div class="alert alert-brand-success alert-dismissible fade show shadow-sm mb-4 d-flex align-items-center" role="alert">
        <i class="bi bi-check-circle me-2 fs-5 flex-shrink-0"></i>
        <div class="flex-grow-1">${sessionScope.tableSuccess}</div>
        <button type="button" class="btn-close" data-bs-dismiss="alert" aria-label="Đóng"></button>
    </div>
</c:if>
<c:if test="${not empty sessionScope.tableError}">
    <div class="alert alert-brand-danger alert-dismissible fade show shadow-sm mb-4 d-flex align-items-center" role="alert">
        <i class="bi bi-exclamation-triangle-fill me-2 fs-5 flex-shrink-0"></i>
        <div class="flex-grow-1">${sessionScope.tableError}</div>
        <button type="button" class="btn-close" data-bs-dismiss="alert" aria-label="Đóng"></button>
    </div>
</c:if>

<style>
    .staff-table-card {
        border-radius: 14px;
        border: 1px solid var(--border-hairline);
        box-shadow: var(--card-shadow);
        background-color: #ffffff;
        overflow: hidden;
        transition: transform 0.2s ease, box-shadow 0.2s ease;
    }
    .staff-table-card:hover {
        transform: translateY(-2px);
        box-shadow: var(--card-shadow-hover);
    }
</style>

<div class="row g-4">
    <c:forEach var="tbl" items="${tables}">
        <div class="col-12 col-sm-6 col-md-4 col-lg-3">
            <div class="card staff-table-card h-100">
                <!-- Phần đầu của Card bàn -->
                <div class="card-header text-center py-4 border-0"
                     style="<c:choose>
                         <c:when test="${tbl.trangThai == 'Trong'}">background-color: var(--mint-bg); color: var(--primary-color);</c:when>
                         <c:when test="${tbl.trangThai == 'CoKhach'}">background-color: #fef2f2; color: #b91c1c;</c:when>
                         <c:otherwise>background-color: var(--bg-canvas); color: var(--text-muted);</c:otherwise>
                     </c:choose>">
                    <i class="bi bi-shop fs-1 d-block mb-2"></i>
                    <h4 class="fw-bold m-0" style="color: inherit;">${tbl.tenBan}</h4>
                </div>
                
                <!-- Phần thân Card -->
                <div class="card-body text-center p-3">
                    <div class="mb-3">
                        <c:choose>
                            <c:when test="${tbl.trangThai == 'Trong'}">
                                <span class="badge-status status-dathanhtoan px-3 py-2">
                                    <i class="bi bi-circle-fill me-1 small"></i> Bàn Trống
                                </span>
                            </c:when>
                            <c:when test="${tbl.trangThai == 'CoKhach'}">
                                <span class="badge-status status-dahuy px-3 py-2">
                                    <i class="bi bi-people-fill me-1"></i> Có Khách
                                </span>
                            </c:when>
                            <c:otherwise>
                                <span class="badge-status px-3 py-2" style="background-color: var(--bg-canvas); color: var(--text-muted); border: 1px solid var(--border-hairline);">
                                    <i class="bi bi-tools me-1"></i> Bảo Trì
                                </span>
                            </c:otherwise>
                        </c:choose>
                    </div>
                    
                    <p class="small mb-0" style="color: var(--text-muted);">Mã QR Code: <code>${tbl.maCodeQR}</code></p>
                </div>
                
                <!-- Nút thao tác ở chân Card -->
                <div class="card-footer bg-white border-0 p-3 pt-0">
                    <form action="${pageContext.request.contextPath}/staff/tables" method="post" class="d-grid gap-2">
                        <input type="hidden" name="tableId" value="${tbl.maBan}">
                        
                        <!-- Nút xem và in mã QR Code đặt món cho bàn -->
                        <button type="button" class="btn btn-brand-outline fw-bold"
                                onclick="showQrModal('${tbl.tenBan}', '${tbl.maCodeQR}')">
                            <i class="bi bi-qr-code-scan me-1" style="color: var(--accent-bronze);"></i> Xem &amp; In Mã QR
                        </button>

                        <c:choose>
                            <c:when test="${tbl.trangThai == 'Trong'}">
                                <input type="hidden" name="status" value="CoKhach">
                                <button type="submit" class="btn btn-danger fw-bold" style="min-height: 44px; border-radius: 10px;">
                                    <i class="bi bi-people-fill me-1"></i> Đổi sang Có Khách
                                </button>
                            </c:when>
                            <c:when test="${tbl.trangThai == 'CoKhach'}">
                                <input type="hidden" name="status" value="Trong">
                                <button type="submit" class="btn btn-brand-primary fw-bold">
                                    <i class="bi bi-check-circle me-1"></i> Đổi sang Bàn Trống
                                </button>
                            </c:when>
                            <c:otherwise>
                                <input type="hidden" name="status" value="Trong">
                                <button type="submit" class="btn btn-brand-primary fw-bold">
                                    <i class="bi bi-wrench me-1"></i> Kết Thúc Bảo Trì (Trống)
                                </button>
                            </c:otherwise>
                        </c:choose>
                        
                        <!-- Lựa chọn chuyển sang bảo trì nhanh -->
                        <c:if test="${tbl.trangThai != 'BaoTri'}">
                            <button type="button" class="btn btn-sm btn-outline-secondary"
                                    onclick="changeToMaintenance(${tbl.maBan}, '${tbl.tenBan}');" style="min-height: 40px; border-radius: 8px; font-size: 0.82rem;">
                                <i class="bi bi-tools me-1"></i> Báo Bảo Trì
                            </button>
                        </c:if>
                    </form>
                </div>
            </div>
        </div>
    </c:forEach>
</div>

<!-- Modal Hiển thị & In QR Code Đặt Món -->
<div class="modal fade" id="qrModal" tabindex="-1" aria-labelledby="qrModalTitle" aria-hidden="true">
    <div class="modal-dialog modal-dialog-centered text-center">
        <div class="modal-content shadow border-0 overflow-hidden" style="border-radius: 16px;">
            <div class="modal-header border-0 text-white p-3" style="background-color: var(--sidebar-bg);">
                <h5 class="modal-title fw-bold mb-0" id="qrModalTitle" style="color: #f8f6f2;">
                    <i class="bi bi-qr-code me-2" style="color: var(--accent-bronze);"></i>Mã QR Đặt Món
                </h5>
                <button type="button" class="btn-close btn-close-white" data-bs-dismiss="modal" aria-label="Đóng"></button>
            </div>
            <div class="modal-body p-4" id="printableQrArea">
                <div class="p-3 rounded-3 d-inline-block shadow-sm mb-3" style="background-color: var(--bg-canvas); border: 1px solid var(--border-hairline);">
                    <h3 class="fw-bold mb-1" id="qrTableName" style="color: var(--text-dark);">Bàn 1</h3>
                    <p class="small mb-3" style="color: var(--text-muted);">Quét mã QR để mở thực đơn &amp; đặt món tại bàn</p>
                    <img id="qrImage" src="" alt="QR Code" class="img-fluid rounded shadow-sm bg-white p-2" style="width: 220px; height: 220px; object-fit: contain;">
                    <div class="mt-3">
                        <small class="d-block" style="color: var(--text-muted);">Đường dẫn quét đặt món:</small>
                        <code class="text-break small fw-bold" id="qrFullUrl" style="color: var(--primary-color);">http://...</code>
                    </div>
                </div>
            </div>
            <div class="modal-footer border-0 p-3 pt-0 justify-content-center gap-2">
                <button type="button" class="btn btn-brand-outline px-4 fw-semibold" data-bs-dismiss="modal">Đóng</button>
                <button type="button" class="btn btn-brand-primary px-4 fw-bold" onclick="window.print()">
                    <i class="bi bi-printer me-1"></i> In Mã QR Bàn
                </button>
            </div>
        </div>
    </div>
</div>

<!-- Form ẩn dùng để gửi yêu cầu chuyển trạng thái bảo trì -->
<form id="maintenanceForm" action="${pageContext.request.contextPath}/staff/tables" method="post" style="display: none;">
    <input type="hidden" name="tableId" id="maintenanceTableId">
    <input type="hidden" name="status" value="BaoTri">
</form>

<script>
    function changeToMaintenance(tableId, tableName) {
        if (confirm("Bạn có chắc chắn muốn đưa " + tableName + " vào trạng thái Bảo trì? Khách hàng sẽ không thể đặt món tại bàn này.")) {
            document.getElementById("maintenanceTableId").value = tableId;
            document.getElementById("maintenanceForm").submit();
        }
    }

    function showQrModal(tableName, qrCode) {
        document.getElementById('qrTableName').textContent = tableName;
        document.getElementById('qrModalTitle').innerHTML = '<i class="bi bi-qr-code me-2"></i>Mã QR Đặt Món - ' + tableName;
        
        // Tạo đường dẫn URL đầy đủ tới trang menu của bàn
        const baseUrl = window.location.protocol + "//" + window.location.host + "${pageContext.request.contextPath}/menu?table=" + qrCode;
        document.getElementById('qrFullUrl').textContent = baseUrl;
        
        // Tạo ảnh QR Code động
        const qrApiUrl = "https://api.qrserver.com/v1/create-qr-code/?size=250x250&data=" + encodeURIComponent(baseUrl);
        document.getElementById('qrImage').src = qrApiUrl;
        
        const modal = new bootstrap.Modal(document.getElementById('qrModal'));
        modal.show();
    }
</script>

<%
    session.removeAttribute("tableSuccess");
    session.removeAttribute("tableError");
%>

<jsp:include page="common/staff-footer.jsp" />
