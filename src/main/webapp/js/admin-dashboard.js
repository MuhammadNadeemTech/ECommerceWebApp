/* Admin dashboard */

document.addEventListener('DOMContentLoaded', async () => {
    await renderLayout('admin');
    await requireAdmin();

    try {
        const s = await api('/admin/stats');

        const stat = (label, value, color = '') =>
            `<div class="stat ${color}"><div class="label">${label}</div><div class="value">${value}</div></div>`;
        document.getElementById('stats').innerHTML =
            stat('Total Sales', money(s.totalSales), 'green') +
            stat('Total Orders', s.totalOrders, 'blue') +
            stat('Pending Orders', s.pendingOrders, 'orange') +
            stat('Active Products', s.totalProducts) +
            stat('Low Stock', s.lowStock, 'red') +
            stat('Customers', s.totalCustomers, 'blue');

        document.getElementById('recent').innerHTML = s.recentOrders.length === 0
            ? '<p class="muted">No orders yet.</p>'
            : `<table class="table">
                 <thead><tr><th>#</th><th>Customer</th><th>Total</th><th>Status</th></tr></thead>
                 <tbody>${s.recentOrders.map(o => `
                    <tr>
                        <td><a href="../order.html?id=${o.id}">#${o.id}</a></td>
                        <td>${escapeHtml(o.customerName)}</td>
                        <td>${money(o.totalAmount)}</td>
                        <td>${statusBadge(o.status)}</td>
                    </tr>`).join('')}</tbody>
               </table>`;

        document.getElementById('top').innerHTML = s.topProducts.length === 0
            ? '<p class="muted">No sales yet.</p>'
            : s.topProducts.map((p, i) => `
                <div class="summary-row">
                    <span>${i + 1}. ${escapeHtml(p.name)}</span>
                    <span class="muted">${p.unitsSold} sold &middot; ${money(p.revenue)}</span>
                </div>`).join('');

        document.getElementById('low').innerHTML = s.lowStockProducts.length === 0
            ? '<p class="muted">All products have enough stock.</p>'
            : s.lowStockProducts.map(p => `
                <div class="summary-row">
                    <span>${escapeHtml(p.name)}</span>
                    ${stockBadge(p.stock)}
                </div>`).join('');
    } catch (e) {
        toast(e.message, 'error');
    }
});
