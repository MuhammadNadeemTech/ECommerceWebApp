/* My Orders page */

document.addEventListener('DOMContentLoaded', async () => {
    await renderLayout('orders');
    await requireLogin();
    const box = document.getElementById('orders');

    try {
        const orders = await api('/orders');
        if (orders.length === 0) {
            box.innerHTML = `<div class="empty"><h3>You have no orders yet</h3>
                <a class="btn" href="index.html">Start shopping</a></div>`;
            return;
        }
        box.innerHTML = `
            <div class="card table-wrap">
                <table class="table">
                    <thead><tr><th>Order #</th><th>Date</th><th>Items</th><th>Total</th><th>Status</th><th></th></tr></thead>
                    <tbody>
                    ${orders.map(o => `
                        <tr>
                            <td><b>#${o.id}</b></td>
                            <td>${formatDate(o.orderDate)}</td>
                            <td>${o.itemCount}</td>
                            <td>${money(o.totalAmount)}</td>
                            <td>${statusBadge(o.status)}</td>
                            <td><a class="btn btn-outline btn-sm" href="order.html?id=${o.id}">Track order</a></td>
                        </tr>`).join('')}
                    </tbody>
                </table>
            </div>`;
    } catch (e) {
        box.innerHTML = `<div class="empty">${escapeHtml(e.message)}</div>`;
    }
});
