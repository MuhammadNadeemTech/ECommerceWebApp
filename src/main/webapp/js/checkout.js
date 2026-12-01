/* Checkout page: shipping form + order summary */

function renderSummary(cart) {
    const items = cart.items.map(i => `
        <div class="summary-row">
            <span>${escapeHtml(i.name)} &times; ${i.quantity}</span>
            <span>${money(i.lineTotal)}</span>
        </div>`).join('');

    document.getElementById('summary').innerHTML = `
        <h3 style="margin-top:0">Your Order</h3>
        ${items}
        <hr>
        <div class="summary-row"><span>Subtotal</span><span>${money(cart.subtotal)}</span></div>
        <div class="summary-row"><span>Shipping</span>
            <span>${Number(cart.shippingFee) === 0 ? 'FREE' : money(cart.shippingFee)}</span></div>
        <div class="summary-row summary-total"><span>Total</span><span>${money(cart.total)}</span></div>
        <p class="note">You pay in cash when the order arrives.</p>`;
}

document.addEventListener('DOMContentLoaded', async () => {
    await renderLayout();
    const user = await requireLogin();

    const cart = await api('/cart');
    if (cart.items.length === 0) {
        location.href = 'cart.html';
        return;
    }
    renderSummary(cart);

    // fill name and phone from the account
    document.getElementById('shippingName').value = user.fullName;
    document.getElementById('shippingPhone').value = user.phone || '';

    const error = document.getElementById('error');
    const button = document.getElementById('place-btn');

    document.getElementById('checkout-form').addEventListener('submit', async event => {
        event.preventDefault();
        showFormError(error, '');
        const body = {
            shippingName: document.getElementById('shippingName').value.trim(),
            shippingPhone: document.getElementById('shippingPhone').value.trim(),
            shippingAddress: document.getElementById('shippingAddress').value.trim(),
            city: document.getElementById('city').value.trim()
        };
        if (Object.values(body).some(v => !v)) {
            showFormError(error, 'Please fill in all shipping details.');
            return;
        }

        button.disabled = true;           // stop double clicks = double orders
        button.textContent = 'Placing order...';
        try {
            const result = await api('/orders/checkout', { method: 'POST', body });
            location.href = `order.html?id=${result.orderId}&placed=1`;
        } catch (e) {
            showFormError(error, e.message);
            button.disabled = false;
            button.textContent = 'Place Order';
        }
    });
});
