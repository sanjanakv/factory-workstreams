import { deleteContact, listContacts } from '../api.js';
import { confirmDialog, debounce, el, renderLoading, renderTable, showErrorToast, showToast } from '../ui.js';
import { button, fullName, orDash, pageHeader, renderLoadError } from './common.js';
import { openContactModal } from './contact-form.js';

/**
 * Renders the Contacts view: searchable table with add/edit modal and delete.
 * @param {HTMLElement} root fresh container for this navigation (detached if the user navigates away)
 * @returns {Promise<void>}
 */
export async function render(root) {
    const searchInput = el('input', {
        type: 'search',
        id: 'contact-search',
        class: 'search-input',
        placeholder: 'Search by name or email',
        autocomplete: 'off',
    });
    const listRegion = el('div', { class: 'list-region' });
    const addButton = button('Add contact', () => openContactModal({ onSaved: () => load() }), { variant: 'primary' });

    root.append(
        pageHeader('Contacts', addButton),
        el('div', { class: 'toolbar', role: 'search' },
            el('label', { for: 'contact-search', class: 'visually-hidden' }, 'Search contacts'),
            searchInput,
        ),
        listRegion,
    );

    // Responses can arrive out of order while the user types; only the latest one is rendered.
    let latestRequest = 0;

    async function load() {
        const search = searchInput.value.trim();
        const requestId = ++latestRequest;
        listRegion.replaceChildren(renderLoading('Loading contacts…'));
        let contacts;
        try {
            contacts = await listContacts(search || undefined);
        } catch (err) {
            if (requestId !== latestRequest) {
                return;
            }
            showErrorToast(err);
            listRegion.replaceChildren(renderLoadError(err, load));
            return;
        }
        if (requestId !== latestRequest) {
            return;
        }
        listRegion.replaceChildren(renderTable({
            caption: search ? `Contacts matching “${search}”` : 'All contacts',
            emptyMessage: search ? `No contacts match “${search}”.` : 'No contacts yet. Add your first contact.',
            rows: contacts,
            columns: [
                { header: 'Name', render: (c) => el('a', { href: `#/contacts/${c.id}` }, fullName(c)) },
                { header: 'Email', key: 'email' },
                { header: 'Phone', render: (c) => orDash(c.phone) },
                { header: 'Company', render: (c) => orDash(c.companyName) },
                {
                    header: 'Actions',
                    className: 'table-actions',
                    render: (c) => el('div', { class: 'row-actions' },
                        button('Edit', () => openContactModal({ contact: c, onSaved: () => load() }),
                            { small: true, ariaLabel: `Edit ${fullName(c)}` }),
                        button('Delete', () => remove(c), { small: true, variant: 'danger', ariaLabel: `Delete ${fullName(c)}` }),
                    ),
                },
            ],
        }));
    }

    async function remove(contact) {
        const confirmed = await confirmDialog({
            title: 'Delete contact',
            message: `Delete ${fullName(contact)}? This cannot be undone.`,
        });
        if (!confirmed) {
            return;
        }
        try {
            await deleteContact(contact.id);
            showToast(`Deleted ${fullName(contact)}.`, 'success');
        } catch (err) {
            showErrorToast(err);
            if (err?.status !== 404) {
                return;
            }
        }
        await load();
        // The deleted row's button is gone; keep keyboard focus on the page instead of <body>.
        addButton.focus();
    }

    searchInput.addEventListener('input', debounce(() => load(), 300));
    await load();
}
