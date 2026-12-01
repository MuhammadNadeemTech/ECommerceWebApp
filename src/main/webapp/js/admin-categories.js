/* Admin: category CRUD */

let categories = [];
let editingId = null;

async function loadCategories() {
    categories = await api('/categories');
    const rows = document.getElementById('rows');
    rows.innerHTML = categories.map(c => `
        <tr>
            <td><b>${escapeHtml(c.name)}</b></td>
            <td class="muted">${escapeHtml(c.description || '')}</td>
            <td>${c.productCount}</td>
            <td class="text-right" style="white-space:nowrap">
                <button class="btn btn-outline btn-sm" data-edit="${c.id}">Edit</button>
                <button class="btn btn-danger btn-sm" data-delete="${c.id}">Delete</button>
            </td>
        </tr>`).join('');

    rows.querySelectorAll('[data-edit]').forEach(b =>
        b.addEventListener('click', () => editCategory(Number(b.dataset.edit))));
    rows.querySelectorAll('[data-delete]').forEach(b =>
        b.addEventListener('click', () => deleteCategory(Number(b.dataset.delete))));
}

function editCategory(id) {
    const c = categories.find(x => x.id === id);
    editingId = id;
    document.getElementById('form-title').textContent = 'Edit Category';
    document.getElementById('name').value = c.name;
    document.getElementById('description').value = c.description || '';
    document.getElementById('name').focus();
}

function clearForm() {
    editingId = null;
    document.getElementById('form-title').textContent = 'Add Category';
    document.getElementById('category-form').reset();
    showFormError(document.getElementById('error'), '');
}

async function saveCategory(event) {
    event.preventDefault();
    const error = document.getElementById('error');
    const body = {
        name: document.getElementById('name').value.trim(),
        description: document.getElementById('description').value.trim()
    };
    if (!body.name) {
        showFormError(error, 'Name is required.');
        return;
    }
    try {
        if (editingId) {
            await api(`/admin/categories/${editingId}`, { method: 'PUT', body });
            toast('Category updated');
        } else {
            await api('/admin/categories', { method: 'POST', body });
            toast('Category added');
        }
        clearForm();
        loadCategories();
    } catch (e) {
        showFormError(error, e.message);
    }
}

async function deleteCategory(id) {
    const c = categories.find(x => x.id === id);
    if (!confirm(`Delete category "${c.name}"?`)) return;
    try {
        await api(`/admin/categories/${id}`, { method: 'DELETE' });
        toast('Category deleted');
        loadCategories();
    } catch (e) {
        toast(e.message, 'error');
    }
}

document.addEventListener('DOMContentLoaded', async () => {
    await renderLayout('admin');
    await requireAdmin();
    document.getElementById('category-form').addEventListener('submit', saveCategory);
    document.getElementById('clear-btn').addEventListener('click', clearForm);
    loadCategories();
});
