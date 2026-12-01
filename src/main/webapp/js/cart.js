/* Shopping cart page */

function renderCart(cart) {
    const box = document.getElementById('cart');
    updateCartCount(cart.itemCount);

    if (cart.items.length === 0) {
        box.innerHTML = `<div class="empty"><h3>Your cart is empty</h3>
            <a class="btn" href="index.html">Start shopping</a></div>`;
        return;
    }

    const allAvailable = cart.items.every(i => i.available);
    const rows = cart.items.map(i => `
        <tr>
            <td>
                <div class="item-cell">
                    <img class="thumb" src="${imageUrl(i.imageUrl)}" alt="">
                    <div>
                        <a href="product.html?id=${i.productId}">${escapeHtml(i.name)}</a>
                        ${i.available ? '' : `<div class="warn-text">Only ${i.stock} in stock. Please lower the quantity.</div>`}
                    </div>
                </div>
            </td>
            <td>${money(i.price)}</td>
            <td>
                <div class="qty">
                    <button type="button" data-change="${i.productId}" data-qty="${i.quantity - 1}" ${i.quantity <= 1 ? 'disabled' : ''}>&minus;</button>
                    <input type="number" value="${i.quantity}" readonly>
                    <button type="button" data-change="${i.productId}" data-qty="${i.quantity + 1}"
                            ${i.quantity >= Math.min(10, i.stock) ? 'disabled' : ''}>+</button>
                </div>
            </td>
            <td><b>${money(i.lineTotal)}</b></td>
            <td><button class="btn btn-gray btn-sm" data-remove="${i.productId}">Remove</button></td>
        </tr>`).join('');

    box.innerHTML = `
        <div class="two-col">
            <div class="card table-wrap">
                <table class="table">
                    <thead><tr><th>Product</th><th>Price</th><th>Quantity</th><th>Total</th><th></th></tr></thead>
                    <tbody>${rows}</tbody>
                </table>
            </div>
            <div class="card">
                <h3 style="margin-top:0">Order Summary</h3>
                <div class="summary-row"><span>Items (${cart.itemCount})</span><span>${money(cart.subtotal)}</span></div>
                <div class="summary-row"><span>Shipping</span>
                    <span>${Number(cart.shippingFee) === 0 ? 'FREE' : money(cart.shippingFee)}</span></div>
                ${Number(cart.shippingFee) > 0 ? '<p class="note">Add more items: free shipping over Rs 5,000.</p>' : ''}
                <div class="summary-row summary-total"><span>Total</span><span>${money(cart.total)}</span></div>
                <a class="btn btn-block ${allAvailable ? '' : 'hidden'}" href="checkout.html">Proceed to Checkout</a>
                ${allAvailable ? '' : '<p class="warn-text">Fix the items marked in red to continue.</p>'}
            </div>
        </div>`;

    box.querySelectorAll('[data-change]').forEach(button =>
        button.addEventListener('click', () => changeQuantity(Number(button.dataset.change), Number(button.dataset.qty))));
    box.querySelectorAll('[data-remove]').forEach(button =>
        button.addEventListener('click', () => removeItem(Number(button.dataset.remove))));
}

async function changeQuantity(productId, quantity) {
    try {
        renderCart(await api(`/cart/${productId}`, { method: 'PUT', body: { quantity } }));
    } catch (e) {
        toast(e.message, 'error');
    }
}

async function removeItem(productId) {
    try {
        renderCart(await api(`/cart/${productId}`, { method: 'DELETE' }));
        toast('Item removed');
    } catch (e) {
        toast(e.message, 'error');
    }
}

document.addEventListener('DOMContentLoaded', async () => {
    await renderLayout();
    await requireLogin();
    try {
        renderCart(await api('/cart'));
    } catch (e) {
        document.getElementById('cart').innerHTML = `<div class="empty">${escapeHtml(e.message)}</div>`;
    }
});
