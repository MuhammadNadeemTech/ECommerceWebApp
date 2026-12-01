/* Admin: all orders + change status (order tracking) */

// same rules as OrderDAO.NEXT_STATUS on the server
const NEXT = {
    PENDING: ['CONFIRMED', 'CANCELLED'],
    CONFIRMED: ['SHIPPED', 'CANCELLED'],
    SHIPPED: ['DELIVERED'],
    DELIVERED: [],
    CANCELLED: []
};

async function loadOrders() {
    const status = document.getElementById('status-filter').value;
    const orders = await api('/admin/orders' + (status ? '?status=' + status : ''));
    document.getElementById('count').textContent = `${orders.length} order(s)`;
    const rows = document.getElementById('rows');

    if (orders.length === 0) {
        rows.innerHTML = '<tr><td colspan="8" class="muted">No orders found.</td></tr>';
        return;
    }
    rows.innerHTML = orders.map(o => {
        const options = NEXT[o.status];
        const changer = options.length === 0
            ? '<span class="muted">Final</span>'
            : `<select class="input" data-order="${o.id}" style="width:auto">
                   <option value="">Move to...</option>
                   ${options.map(s => `<option value="${s}">${s.charAt(0) + s.slice(1).toLowerCase()}</option>`).join('')}
               </select>`;
        return `
            <tr>
                <td><b>#${o.id}</b></td>
                <td>${escapeHtml(o.customerName)}<br><span class="muted">${escapeHtml(o.customerEmail)}</span></td>
                <td>${formatDate(o.orderDate)}</td>
                <td>${escapeHtml(o.city)}</td>
                <td>${money(o.totalAmount)}</td>
                <td>${statusBadge(o.status)}</td>
                <td>${changer}</td>
                <td><a class="btn btn-outline btn-sm" href="../order.html?id=${o.id}">View</a></td>
            </tr>`;
    }).join('');

    rows.querySelectorAll('select[data-order]').forEach(select =>
        select.addEventListener('change', () => changeStatus(Number(select.dataset.order), select)));
}

async function changeStatus(orderId, select) {
    const status = select.value;
    if (!status) return;
    const note = prompt(`Change order #${orderId} to ${status}.\nNote for the customer (optional):`, '');
    if (note === null) {        // admin pressed Cancel
        select.value = '';
        return;
    }
    try {
        const result = await api(`/admin/orders/${orderId}/status`, { method: 'PUT', body: { status, note } });
        toast(result.message);
        loadOrders();
    } catch (e) {
        toast(e.message, 'error');
        select.value = '';
    }
}

document.addEventListener('DOMContentLoaded', async () => {
    await renderLayout('admin');
    await requireAdmin();
    document.getElementById('status-filter').addEventListener('change', loadOrders);
    loadOrders();
});
