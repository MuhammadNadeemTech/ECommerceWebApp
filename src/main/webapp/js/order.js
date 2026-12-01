/* Order details + ORDER TRACKING: order.html?id=5 */

const STEPS = ['PENDING', 'CONFIRMED', 'SHIPPED', 'DELIVERED'];
const STEP_NAMES = { PENDING: 'Order Placed', CONFIRMED: 'Confirmed', SHIPPED: 'Shipped', DELIVERED: 'Delivered' };

function trackerHtml(order) {
    // time of each step, from the history table (filled by the database trigger)
    const times = {};
    order.history.forEach(h => { times[h.status] = h.changedAt; });

    if (order.status === 'CANCELLED') {
        return `<div class="cancelled-box">This order was cancelled on ${formatDate(times.CANCELLED, true)}.</div>`;
    }
    const currentIndex = STEPS.indexOf(order.status);
    return `<div class="tracker">${STEPS.map((step, i) => {
        const state = i < currentIndex || order.status === 'DELIVERED' ? 'done' : (i === currentIndex ? 'current' : '');
        return `<div class="step ${state}">
                    <div class="dot">${i < currentIndex || order.status === 'DELIVERED' ? '&#10003;' : i + 1}</div>
                    <div class="label">${STEP_NAMES[step]}</div>
                    <div class="time">${times[step] ? formatDate(times[step], true) : ''}</div>
                </div>`;
    }).join('')}</div>`;
}

async function loadOrder(id, user) {
    const box = document.getElementById('order');
    try {
        const o = await api(`/orders/${id}`);
        const items = o.items.map(i => `
            <tr>
                <td><div class="item-cell"><img class="thumb" src="${imageUrl(i.imageUrl)}" alt="">
                    ${escapeHtml(i.productName)}</div></td>
                <td>${money(i.unitPrice)}</td>
                <td>${i.quantity}</td>
                <td><b>${money(i.lineTotal)}</b></td>
            </tr>`).join('');

        const history = o.history.map(h => `
            <li><b>${escapeHtml(h.status)}</b> &middot; ${formatDate(h.changedAt, true)}
                ${h.note ? `<span class="muted">&middot; ${escapeHtml(h.note)}</span>` : ''}</li>`).join('');

        box.innerHTML = `
            ${getParam('placed') ? '<div class="card" style="background:#dcfce7; border-color:#86efac; margin-bottom:18px;"><b>Thank you! Your order has been placed.</b> You will pay in cash on delivery.</div>' : ''}
            <div class="card" style="margin-bottom:20px;">
                <div style="display:flex; justify-content:space-between; flex-wrap:wrap; gap:10px;">
                    <div>
                        <h2 style="margin:0">Order #${o.id}</h2>
                        <span class="muted">Placed on ${formatDate(o.orderDate, true)}</span>
                    </div>
                    <div>${statusBadge(o.status)}</div>
                </div>
                ${trackerHtml(o)}
                ${o.status === 'PENDING' && o.userId === user.id
                    ? '<button class="btn btn-danger btn-sm" id="cancel-btn">Cancel Order</button>' : ''}
            </div>

            <div class="two-col">
                <div class="card table-wrap">
                    <h3 style="margin-top:0">Items</h3>
                    <table class="table">
                        <thead><tr><th>Product</th><th>Price</th><th>Qty</th><th>Total</th></tr></thead>
                        <tbody>${items}</tbody>
                    </table>
                </div>
                <div>
                    <div class="card" style="margin-bottom:20px;">
                        <h3 style="margin-top:0">Payment</h3>
                        <div class="summary-row"><span>Subtotal</span><span>${money(o.subtotal)}</span></div>
                        <div class="summary-row"><span>Shipping</span><span>${Number(o.shippingFee) === 0 ? 'FREE' : money(o.shippingFee)}</span></div>
                        <div class="summary-row summary-total"><span>Total</span><span>${money(o.totalAmount)}</span></div>
                        <p class="note">${escapeHtml(o.paymentMethod)}</p>
                    </div>
                    <div class="card" style="margin-bottom:20px;">
                        <h3 style="margin-top:0">Shipping To</h3>
                        <p style="margin:0">${escapeHtml(o.shippingName)}<br>${escapeHtml(o.shippingPhone)}<br>
                           ${escapeHtml(o.shippingAddress)}<br>${escapeHtml(o.city)}</p>
                    </div>
                    <div class="card">
                        <h3 style="margin-top:0">Tracking History</h3>
                        <ul class="history">${history}</ul>
                    </div>
                </div>
            </div>`;

        document.getElementById('cancel-btn')?.addEventListener('click', async () => {
            if (!confirm('Cancel this order?')) return;
            try {
                await api(`/orders/${o.id}/cancel`, { method: 'POST' });
                toast('Order cancelled');
                loadOrder(id, user);
            } catch (e) {
                toast(e.message, 'error');
            }
        });
    } catch (e) {
        box.innerHTML = `<div class="empty">${escapeHtml(e.message)}</div>`;
    }
}

document.addEventListener('DOMContentLoaded', async () => {
    await renderLayout('orders');
    const user = await requireLogin();
    if (user.role === 'ADMIN') {
        const back = document.getElementById('back-link');
        back.href = 'admin/orders.html';
        back.innerHTML = '&larr; Back to all orders';
    }
    loadOrder(Number(getParam('id')), user);
});
