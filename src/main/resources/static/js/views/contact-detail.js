import { createNote, deleteContact, getContact, listContactNotes, listDeals } from '../api.js';
import {
    confirmDialog, el, formatCurrency, formatDate, renderEmpty, renderForm, renderLoading, renderTable,
    showErrorToast, showToast,
} from '../ui.js';
import { button, fullName, orDash, pageHeader, renderLoadError, stageBadge } from './common.js';
import { openContactModal } from './contact-form.js';

function panel(id, title, ...children) {
    return el('section', { class: 'panel', 'aria-labelledby': id },
        el('h2', { id }, title),
        children,
    );
}

function detailRow(term, value) {
    return [el('dt', {}, term), el('dd', {}, value)];
}

function notesTimeline(notes) {
    if (notes.length === 0) {
        return renderEmpty('No notes yet. Add the first one above.');
    }
    return el('ol', { class: 'timeline' }, notes.map((note) => el('li', { class: 'timeline-item' },
        el('time', { class: 'timeline-date', datetime: note.createdAt }, formatDate(note.createdAt)),
        el('p', { class: 'timeline-body' }, note.body),
    )));
}

/**
 * Renders the Contact view: contact info, their deals, and a notes timeline with an add-note form.
 * @param {HTMLElement} root fresh container for this navigation (detached if the user navigates away)
 * @param {{id: number}} params from #/contacts/:id
 * @returns {Promise<void>}
 */
export async function render(root, { id }) {
    const body = el('div', { class: 'contact-detail' }, renderLoading('Loading contact…'));
    root.replaceChildren(
        el('p', { class: 'back-link' }, el('a', { href: '#/contacts' }, '← All contacts')),
        body,
    );
    const rerender = () => render(root, { id });

    // Started together; deals and notes failures are shown in their own panels.
    const dealsRequest = listDeals({ contactId: id });
    const notesRequest = listContactNotes(id);
    dealsRequest.catch(() => {});
    notesRequest.catch(() => {});

    let contact;
    try {
        contact = await getContact(id);
    } catch (err) {
        showErrorToast(err);
        body.replaceChildren(err?.status === 404
            ? el('div', { class: 'error-state', role: 'alert' },
                el('h1', {}, 'Contact not found'),
                el('p', {}, 'This contact does not exist or was deleted. ', el('a', { href: '#/contacts' }, 'Back to contacts'), '.'))
            : renderLoadError(err, rerender));
        return;
    }
    if (root.isConnected) {
        document.title = `${fullName(contact)} · CRM`;
    }

    const name = fullName(contact);
    const dealsRegion = el('div', { class: 'list-region' }, renderLoading('Loading deals…'));
    const notesRegion = el('div', { class: 'list-region' }, renderLoading('Loading notes…'));

    const noteForm = renderForm({
        fields: [{ name: 'body', label: 'New note', type: 'textarea', required: true, placeholder: 'What happened?' }],
        submitLabel: 'Add note',
        onSubmit: async (values) => {
            await createNote({ contactId: id, body: values.body });
            noteForm.form.reset();
            showToast('Note added.', 'success');
            await loadNotes(listContactNotes(id));
        },
    });
    noteForm.form.classList.add('note-form');

    body.replaceChildren(
        pageHeader(name,
            button('Edit', () => openContactModal({ contact, onSaved: rerender }), { ariaLabel: `Edit ${name}` }),
            button('Delete', remove, { variant: 'danger', ariaLabel: `Delete ${name}` }),
        ),
        el('div', { class: 'detail-layout' },
            panel('contact-info-heading', 'Details',
                el('dl', { class: 'detail-list' },
                    detailRow('Email', el('a', { href: `mailto:${contact.email}` }, contact.email)),
                    detailRow('Phone', orDash(contact.phone)),
                    detailRow('Company', orDash(contact.companyName)),
                    detailRow('Added', formatDate(contact.createdAt)),
                ),
            ),
            panel('contact-deals-heading', 'Deals', dealsRegion),
            panel('contact-notes-heading', 'Notes', noteForm.form, notesRegion),
        ),
    );

    async function loadDeals(requestPromise) {
        dealsRegion.replaceChildren(renderLoading('Loading deals…'));
        try {
            const deals = await requestPromise;
            dealsRegion.replaceChildren(renderTable({
                caption: `Deals for ${name}`,
                emptyMessage: 'No deals for this contact yet.',
                rows: deals,
                columns: [
                    { header: 'Title', key: 'title' },
                    { header: 'Stage', render: (d) => stageBadge(d.stage) },
                    { header: 'Amount', className: 'numeric', render: (d) => formatCurrency(d.amount) },
                    { header: 'Updated', render: (d) => formatDate(d.updatedAt) },
                ],
            }));
        } catch (err) {
            showErrorToast(err);
            dealsRegion.replaceChildren(renderLoadError(err, () => loadDeals(listDeals({ contactId: id }))));
        }
    }

    async function loadNotes(requestPromise) {
        notesRegion.replaceChildren(renderLoading('Loading notes…'));
        try {
            notesRegion.replaceChildren(notesTimeline(await requestPromise));
        } catch (err) {
            showErrorToast(err);
            notesRegion.replaceChildren(renderLoadError(err, () => loadNotes(listContactNotes(id))));
        }
    }

    async function remove() {
        const confirmed = await confirmDialog({
            title: 'Delete contact',
            message: `Delete ${name}? This cannot be undone.`,
        });
        if (!confirmed) {
            return;
        }
        try {
            await deleteContact(id);
        } catch (err) {
            showErrorToast(err);
            return;
        }
        showToast(`Deleted ${name}.`, 'success');
        location.hash = '#/contacts';
    }

    await Promise.all([loadDeals(dealsRequest), loadNotes(notesRequest)]);
}
