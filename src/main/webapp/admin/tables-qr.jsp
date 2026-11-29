<%@ page contentType="text/html;charset=UTF-8" language="java" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>

<jsp:include page="common/header.jsp" />

<div class="container-fluid px-0">
    <!-- Header -->
    <div class="row mb-4 align-items-center g-3 no-print">
        <div class="col-12 col-md-7">
            <h2 class="page-header-title">Tạo &amp; In Mã QR Vị Trí Bàn</h2>
            <p class="page-header-subtitle">Xem nhanh, tải ảnh hoặc in hàng loạt thẻ mã QR đặt món tận bàn cho The Cow Coffee.</p>
        </div>
        <div class="col-12 col-md-5 text-md-end d-flex flex-wrap justify-content-md-end gap-2">
            <a href="${pageContext.request.contextPath}/admin/tables" class="btn btn-brand-outline btn-sm">
                <i class="bi bi-arrow-left me-1"></i>Quay lại sơ đồ bàn
            </a>
            <c:if test="${not empty tables}">
                <button type="button" class="btn btn-brand-primary btn-sm" onclick="window.print()">
                    <i class="bi bi-printer-fill me-1"></i>In tất cả mã QR (${tables.size()})
                </button>
            </c:if>
        </div>
    </div>

    <!-- Thông báo lỗi nếu có -->
    <c:if test="${not empty errorMessage}">
        <div class="alert alert-danger alert-dismissible fade show border-0 shadow-sm mb-4 no-print" role="alert" style="border-radius: 12px;">
            <i class="bi bi-exclamation-triangle-fill me-2"></i>${errorMessage}
            <button type="button" class="btn-close" data-bs-dismiss="alert" aria-label="Đóng"></button>
        </div>
    </c:if>

    <!-- Thanh tìm kiếm nhanh -->
    <c:if test="${not empty tables}">
        <div class="custom-card p-3 mb-4 no-print">
            <div class="row g-3 align-items-center">
                <div class="col-12 col-md-6">
                    <div class="input-group">
                        <span class="input-group-text bg-white"><i class="bi bi-search text-muted"></i></span>
                        <input type="text"
                               id="qrFilterInput"
                               class="form-control border-start-0 ps-0"
                               placeholder="Tìm theo tên bàn hoặc mã QR..."
                               aria-label="Tìm theo tên bàn hoặc mã QR"
                               oninput="filterQrCards()">
                    </div>
                </div>
                <div class="col-12 col-md-6 text-md-end text-muted small">
                    Tổng số bàn sẵn sàng in QR: <strong style="color: var(--text-dark);">${tables.size()} bàn</strong>
                </div>
            </div>
        </div>
    </c:if>

    <!-- Lưới thẻ QR Code từng bàn -->
    <c:choose>
        <c:when test="${not empty tables}">
            <div class="row g-4 qr-print-grid" id="qrCardsContainer">
                <c:forEach var="table" items="${tables}">
                    <c:choose>
                        <c:when test="${not empty table.maCodeQR}">
                            <c:set var="resolvedQrCode" value="${table.maCodeQR}" />
                        </c:when>
                        <c:otherwise>
                            <c:set var="resolvedQrCode" value="TABLE_${table.maBan}" />
                        </c:otherwise>
                    </c:choose>
                    <div class="col-12 col-sm-6 col-lg-4 col-xl-3 qr-card-col"
                         data-search="${table.tenBan} ${resolvedQrCode}">
                        <div class="custom-card qr-table-card h-100 mb-0 text-center d-flex flex-column justify-content-between"
                             data-table-id="${table.maBan}"
                             data-table-name="${table.tenBan}"
                             data-qr-code="${resolvedQrCode}">
                            <div>
                                <div class="d-flex align-items-center justify-content-center gap-2 mb-2">
                                    <img src="${pageContext.request.contextPath}/images/the-cow-coffee-logo.png"
                                         alt="Logo The Cow Coffee"
                                         style="width: 28px; height: 28px; border-radius: 50%; object-fit: cover;">
                                    <span class="fw-bold" style="color: var(--primary-color); font-size: 0.95rem;">The Cow Coffee</span>
                                </div>

                                <span class="badge rounded-pill px-3 py-1 fw-bold mb-3"
                                      style="background-color: var(--sidebar-bg); color: #ffffff; font-size: 0.92rem;">
                                    <i class="bi bi-geo-alt-fill me-1"></i>${table.tenBan}
                                </span>

                                <div class="p-2 bg-white rounded-3 border mx-auto mb-3 position-relative"
                                     style="width: 196px; height: 196px; display: flex; align-items: center; justify-content: center;">
                                    <div class="qr-loading text-muted small">
                                        <span class="spinner-border spinner-border-sm d-block mx-auto mb-2" role="status" aria-hidden="true"></span>
                                        Đang tạo QR...
                                    </div>
                                    <img class="qr-card-img img-fluid rounded d-none"
                                         alt="Mã QR ${table.tenBan}"
                                         style="width: 176px; height: 176px; object-fit: contain;">
                                    <div class="qr-error d-none text-danger small px-2">
                                        <i class="bi bi-wifi-off d-block fs-4 mb-1"></i>
                                        Không tải được ảnh QR
                                    </div>
                                </div>

                                <div class="mb-2">
                                    <code class="px-2 py-1 rounded small fw-semibold"
                                          style="background-color: var(--bg-canvas); color: var(--text-dark); border: 1px solid var(--border-hairline);">
                                        ${resolvedQrCode}
                                    </code>
                                </div>
                                <p class="text-muted small mb-3">Quét mã bằng camera để gọi món tại bàn</p>
                            </div>

                            <div class="d-flex flex-wrap justify-content-center gap-2 pt-2 border-top no-print">
                                <button type="button"
                                        class="btn btn-sm btn-brand-outline"
                                        onclick="copyTableQrUrl(this)"
                                        title="Sao chép đường dẫn">
                                    <i class="bi bi-link-45deg me-1"></i><span>Sao chép</span>
                                </button>
                                <a href="#"
                                   class="btn btn-sm btn-brand-outline qr-download-link"
                                   download="qr-${resolvedQrCode}.png"
                                   target="_blank"
                                   title="Tải ảnh QR">
                                    <i class="bi bi-download"></i>
                                </a>
                                <button type="button"
                                        class="btn btn-sm btn-brand-primary"
                                        onclick="printSingleQrCard(this)">
                                    <i class="bi bi-printer me-1"></i>In thẻ
                                </button>
                            </div>
                        </div>
                    </div>
                </c:forEach>
            </div>
        </c:when>
        <c:otherwise>
            <div class="custom-card mb-0">
                <div class="empty-state-box">
                    <i class="bi bi-qr-code empty-state-icon" aria-hidden="true"></i>
                    <p class="mb-3">Chưa có bàn nào trong hệ thống để tạo mã QR.</p>
                    <a href="${pageContext.request.contextPath}/admin/tables" class="btn btn-sm btn-brand-primary">
                        <i class="bi bi-plus-circle me-1"></i>Đi đến Sơ đồ bàn để thêm mới
                    </a>
                </div>
            </div>
        </c:otherwise>
    </c:choose>
</div>

<script>
    document.addEventListener('DOMContentLoaded', function () {
        const contextPath = '${pageContext.request.contextPath}';
        const cards = document.querySelectorAll('.qr-table-card');

        cards.forEach(function (card) {
            const tableId = card.getAttribute('data-table-id');
            const fullMenuUrl = window.location.protocol + '//' + window.location.host + contextPath + '/menu?tableId=' + tableId;
            const qrImgUrl = 'https://api.qrserver.com/v1/create-qr-code/?size=250x250&data=' + encodeURIComponent(fullMenuUrl);
            card.setAttribute('data-full-url', fullMenuUrl);
            card.setAttribute('data-qr-img-url', qrImgUrl);

            const img = card.querySelector('.qr-card-img');
            const loading = card.querySelector('.qr-loading');
            const errorBox = card.querySelector('.qr-error');
            const downloadBtn = card.querySelector('.qr-download-link');

            if (downloadBtn) {
                downloadBtn.href = qrImgUrl;
            }

            if (img) {
                img.onload = function () {
                    if (loading) loading.classList.add('d-none');
                    img.classList.remove('d-none');
                };
                img.onerror = function () {
                    if (loading) loading.classList.add('d-none');
                    if (errorBox) errorBox.classList.remove('d-none');
                };
                img.src = qrImgUrl;
            }
        });
    });

    function filterQrCards() {
        const input = document.getElementById('qrFilterInput');
        if (!input) return;
        const q = input.value.trim().toLowerCase();
        const cols = document.querySelectorAll('#qrCardsContainer .qr-card-col');
        cols.forEach(function (col) {
            const haystack = (col.getAttribute('data-search') || '').toLowerCase();
            col.style.display = haystack.indexOf(q) > -1 ? '' : 'none';
        });
    }

    function copyTableQrUrl(btn) {
        const card = btn.closest('.qr-table-card');
        if (!card) return;
        const url = card.getAttribute('data-full-url') || '';
        const label = btn.querySelector('span');

        if (navigator.clipboard && navigator.clipboard.writeText) {
            navigator.clipboard.writeText(url).then(function () {
                if (label) {
                    const prev = label.textContent;
                    label.textContent = 'Đã chép';
                    setTimeout(function () { label.textContent = prev; }, 1600);
                }
            });
        }
    }

    function printSingleQrCard(btn) {
        const card = btn.closest('.qr-table-card');
        if (!card) return;
        const tableName = card.getAttribute('data-table-name') || 'Bàn';
        const qrCode = card.getAttribute('data-qr-code') || '';
        const fullUrl = card.getAttribute('data-full-url') || '';
        const qrImgUrl = 'https://api.qrserver.com/v1/create-qr-code/?size=300x300&data=' + encodeURIComponent(fullUrl);
        const logoUrl = window.location.protocol + '//' + window.location.host + '${pageContext.request.contextPath}/images/the-cow-coffee-logo.png';

        const printWindow = window.open('', '_blank', 'width=520,height=640');
        if (!printWindow) return;

        const doc = printWindow.document;
        doc.open();
        doc.write('<!DOCTYPE html><html lang="vi"><head><meta charset="UTF-8"><title>In Mã QR</title>' +
            '<style>' +
            'body{font-family:system-ui,sans-serif;text-align:center;padding:36px 20px;background:#fff;color:#2d1a12;}' +
            '.qr-card{border:3px solid #00704a;border-radius:20px;padding:28px;max-width:360px;margin:0 auto;}' +
            '.brand{display:flex;align-items:center;justify-content:center;gap:10px;margin-bottom:6px;}' +
            '.brand img{width:38px;height:38px;border-radius:50%;}' +
            '.brand-name{color:#00704a;font-size:22px;font-weight:800;}' +
            '.sub{color:#b5835a;font-size:13px;font-weight:600;margin-bottom:18px;}' +
            '.table-pill{background:#1e3932;color:#fff;font-size:20px;font-weight:700;padding:8px 22px;border-radius:999px;display:inline-block;margin-bottom:18px;}' +
            '.qr-img{width:220px;height:220px;margin-bottom:14px;}' +
            '.code{font-family:monospace;font-size:13px;color:#6e625e;margin-bottom:10px;}' +
            '.instruction{font-size:13px;color:#2d1a12;font-weight:600;line-height:1.45;}' +
            '</style></head><body>' +
            '<div class="qr-card">' +
            '<div class="brand"><img src="' + logoUrl + '" alt="Logo"><span class="brand-name">The Cow Coffee</span></div>' +
            '<div class="sub">Coffee and Chill</div>' +
            '<div class="table-pill" id="printTableTitle"></div>' +
            '<div><img src="' + qrImgUrl + '" class="qr-img" alt="QR Code"></div>' +
            '<div class="code" id="printQrCode"></div>' +
            '<div class="instruction">Quét mã QR bằng Camera điện thoại<br>để xem Thực Đơn &amp; Đặt Món tận bàn</div>' +
            '</div></body></html>');
        doc.close();

        doc.getElementById('printTableTitle').textContent = tableName;
        doc.getElementById('printQrCode').textContent = qrCode;

        printWindow.onload = function () {
            setTimeout(function () {
                printWindow.print();
                printWindow.close();
            }, 500);
        };
    }
</script>

<jsp:include page="common/footer.jsp" />
