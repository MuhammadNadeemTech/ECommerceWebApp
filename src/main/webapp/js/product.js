/* Product detail page: product.html?id=5 */

document.addEventListener('DOMContentLoaded', async () => {
    renderLayout('shop');
    const box = document.getElementById('product');
    const id = Number(getParam('id'));

    try {
        const p = await api(`/products/${id}`);
        document.title = `${p.name} | ShopEase`;
        const max = Math.min(p.stock, 10);

        box.classList.remove('card');
        box.innerHTML = `
            <div class="detail">
                <img src="${imageUrl(p.imageUrl)}" alt="${escapeHtml(p.name)}">
                <div>
                    <span class="product-cat">${escapeHtml(p.categoryName)}</span>
                    <h1>${escapeHtml(p.name)}</h1>
                    ${stockBadge(p.stock)}
                    <div class="price">${money(p.price)}</div>
                    <p>${escapeHtml(p.description || '')}</p>
                    <p class="note">Free delivery on orders over Rs 5,000. Cash on Delivery.</p>

                    ${p.stock > 0 ? `
                    <div style="display:flex; gap:12px; align-items:center; margin-top:18px;">
                        <div class="qty">
                            <button type="button" id="minus">&minus;</button>
                            <input type="number" id="qty" value="1" min="1" max="${max}">
                            <button type="button" id="plus">+</button>
                        </div>
                        <button class="btn" id="add-btn">Add to Cart</button>
                    </div>` : '<p class="warn-text"><b>This product is out of stock.</b></p>'}
                </div>
            </div>`;

        if (p.stock > 0) {
            const qty = document.getElementById('qty');
            const setQty = n => { qty.value = Math.max(1, Math.min(max, n)); };
            document.getElementById('minus').addEventListener('click', () => setQty(Number(qty.value) - 1));
            document.getElementById('plus').addEventListener('click', () => setQty(Number(qty.value) + 1));
            qty.addEventListener('change', () => setQty(Number(qty.value) || 1));
            document.getElementById('add-btn').addEventListener('click', () => addToCart(p.id, Number(qty.value)));
        }
    } catch (e) {
        box.innerHTML = `<div class="empty">${escapeHtml(e.message)}</div>`;
    }
});
