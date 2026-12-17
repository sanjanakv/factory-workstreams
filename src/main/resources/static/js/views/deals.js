import { STAGES, createDeal, deleteDeal, listContacts, listDeals, updateDeal, updateDealStage } from '../api.js';
import { confirmDialog, el, formatCurrency, renderLoading, showErrorToast, showToast } from '../ui.js';
import { button, fullName, openFormModal, pageHeader, renderLoadError, sortByName, stageLabel } from './common.js';

function dealCount(count) {
    return `${count} ${count === 1 ? 'deal' : 'deals'}`;
}

function sumAmounts(deals) {
    return deals.reduce((total, deal) => total + Number(deal.amount ?? 0), 0);
}

/**
 * Renders the Deals view: kanban board with one column per stage, a stage dropdown per card
 * (PATCH), add/edit modal, delete, and a contact filter.
 * @param {HTMLElement} root fresh container for this navigation (detached if the user navigates away)
 * @returns {Promise<void>}
 */
export async function render(root) {
    const filter = el('select', { id: 'deal-contact-filter', class: 'filter-select' },
        el('option', { value: '' }, 'All contacts'));
    const summary = el('p', { class: 'board-summary' });
    const boardRegion = el('div', { class: 'board-region' });
    const addButton = button('Add deal', () => openDealModal(null), { variant: 'primary' });

    root.append(
        pageHeader('Deals', addButton),
        el('div', { class: 'toolbar' },
            el('label', { for: 'deal-contact-filter' }, 'Contact'),
            filter,
            summary,
        ),
        boardRegion,
    );

    function fillFilter(contacts) {
        const selected = filter.value;
        filter.replaceChildren(
            el('option', { value: '' }, 'All contacts'),
            ...contacts.map((c) => el('option', { value: String(c.id) }, fullName(c))),
        );
        // Keep the current choice when it still exists; otherwise fall back to all contacts.
        filter.value = selected;
        if (filter.value !== selected) {
            filter.value = '';
        }
    }

    // A slow response for an old filter must not overwrite a newer one.
    let latestRequest = 0;

    /**
     * @param {{quiet?: boolean, focusDealId?: number}} [options] quiet keeps the current board
     *   visible while reloading; focusDealId moves focus to that deal's stage dropdown afterwards
     * @returns {Promise<boolean>} true when this request rendered the board
     */
    async function load({ quiet = false, focusDealId } = {}) {
        const requestId = ++latestRequest;
        const contactId = filter.value ? Number(filter.value) : undefined;
        if (!quiet || !boardRegion.firstChild) {
            boardRegion.replaceChildren(renderLoading('Loading deals…'));
            summary.textContent = '';
        }
        boardRegion.setAttribute('aria-busy', 'true');
        let deals;
        try {
            deals = await listDeals({ contactId });
        } catch (err) {
            if (requestId !== latestRequest) {
                return false;
            }
            showErrorToast(err);
            boardRegion.removeAttribute('aria-busy');
            boardRegion.replaceChildren(renderLoadError(err, () => load()));
            return false;
        }
        if (requestId !== latestRequest) {
            return false;
        }
        boardRegion.removeAttribute('aria-busy');
        summary.textContent = `${dealCount(deals.length)} · ${formatCurrency(sumAmounts(deals))}`;
        boardRegion.replaceChildren(renderBoard(deals, contactId !== undefined));
        if (focusDealId !== undefined) {
            boardRegion.querySelector(`[data-deal-id="${focusDealId}"] .stage-select`)?.focus();
        }
        return true;
    }

    function renderBoard(deals, filtered) {
        const byStage = new Map(STAGES.map((stage) => [stage, []]));
        for (const deal of deals) {
            byStage.get(deal.stage)?.push(deal);
        }
        return el('div', { class: 'kanban' },
            STAGES.map((stage) => renderColumn(stage, byStage.get(stage), filtered)));
    }

    function renderColumn(stage, deals, filtered) {
        const headingId = `stage-${stage.toLowerCase()}-heading`;
        return el('section', { class: 'kanban-column', dataset: { stage }, 'aria-labelledby': headingId },
            el('header', { class: 'kanban-column-header' },
                el('h2', { id: headingId }, stageLabel(stage)),
                el('p', { class: 'kanban-column-meta' },
                    el('span', { class: 'kanban-count' }, dealCount(deals.length)),
                    ' · ',
                    el('span', { class: 'kanban-total' }, formatCurrency(sumAmounts(deals))),
                ),
            ),
            el('ul', { class: 'kanban-cards' },
                deals.length
                    ? deals.map(renderCard)
                    : el('li', { class: 'empty-state' }, filtered ? 'No deals for this contact.' : 'No deals')),
        );
    }

    function renderCard(deal) {
        const selectId = `deal-stage-${deal.id}`;
        const stageSelect = el('select', { id: selectId, class: 'stage-select', 'aria-label': `Stage for ${deal.title}` },
            STAGES.map((stage) => el('option', { value: stage }, stageLabel(stage))));
        stageSelect.value = deal.stage;
        stageSelect.addEventListener('change', () => moveDeal(deal, stageSelect));

        return el('li', { class: 'deal-card', dataset: { dealId: String(deal.id), stage: deal.stage } },
            el('h3', { class: 'deal-card-title' }, deal.title),
            el('p', { class: 'deal-card-amount' }, formatCurrency(deal.amount)),
            el('p', { class: 'deal-card-contact' },
                el('a', { href: `#/contacts/${deal.contactId}` }, deal.contactName || `Contact #${deal.contactId}`)),
            el('div', { class: 'deal-card-stage' },
                el('label', { for: selectId }, 'Stage'),
                stageSelect,
            ),
            el('div', { class: 'deal-card-actions' },
                button('Edit', () => openDealModal(deal), { small: true, ariaLabel: `Edit ${deal.title}` }),
                button('Delete', () => remove(deal), { small: true, variant: 'danger', ariaLabel: `Delete ${deal.title}` }),
            ),
        );
    }

    async function moveDeal(deal, stageSelect) {
        const stage = stageSelect.value;
        stageSelect.disabled = true;
        try {
            await updateDealStage(deal.id, stage);
        } catch (err) {
            showErrorToast(err);
            stageSelect.value = deal.stage;
            stageSelect.disabled = false;
            if (err?.status === 404) {
                await load({ quiet: true });
            }
            return;
        }
        showToast(`Moved “${deal.title}” to ${stageLabel(stage)}.`, 'success');
        await load({ quiet: true, focusDealId: deal.id });
    }

    async function openDealModal(deal) {
        let contacts;
        try {
            contacts = sortByName(await listContacts());
        } catch (err) {
            showErrorToast(err);
            return;
        }
        fillFilter(contacts);
        if (contacts.length === 0) {
            showToast('Add a contact first: every deal belongs to a contact.', 'info');
            return;
        }

        const editing = deal !== null;
        openFormModal({
            title: editing ? `Edit ${deal.title}` : 'Add deal',
            submitLabel: editing ? 'Save changes' : 'Add deal',
            fields: [
                { name: 'title', label: 'Title', required: true },
                { name: 'amount', label: 'Amount (USD)', type: 'number', required: true, min: 0, step: '0.01' },
                {
                    name: 'stage',
                    label: 'Stage',
                    type: 'select',
                    required: true,
                    options: STAGES.map((stage) => ({ value: stage, label: stageLabel(stage) })),
                },
                {
                    name: 'contactId',
                    label: 'Contact',
                    type: 'select',
                    required: true,
                    options: [
                        { value: '', label: 'Select a contact' },
                        ...contacts.map((c) => ({ value: String(c.id), label: fullName(c) })),
                    ],
                },
            ],
            values: editing
                ? { title: deal.title, amount: deal.amount, stage: deal.stage, contactId: String(deal.contactId) }
                : { stage: 'LEAD', contactId: filter.value },
            onSubmit: async (values) => {
                const data = {
                    title: values.title,
                    amount: values.amount,
                    stage: values.stage,
                    contactId: values.contactId ? Number(values.contactId) : null,
                };
                const saved = editing ? await updateDeal(deal.id, data) : await createDeal(data);
                showToast(editing ? `Saved “${saved.title}”.` : `Added “${saved.title}”.`, 'success');
                await load({ quiet: true });
            },
        });
    }

    async function remove(deal) {
        const confirmed = await confirmDialog({
            title: 'Delete deal',
            message: `Delete “${deal.title}”? This cannot be undone.`,
        });
        if (!confirmed) {
            return;
        }
        try {
            await deleteDeal(deal.id);
            showToast(`Deleted “${deal.title}”.`, 'success');
        } catch (err) {
            showErrorToast(err);
            if (err?.status !== 404) {
                return;
            }
        }
        await load({ quiet: true });
        addButton.focus();
    }

    filter.addEventListener('change', () => load());

    const contactsRequest = listContacts().then(
        (contacts) => {
            fillFilter(sortByName(contacts));
            return null;
        },
        (err) => err,
    );
    const [boardLoaded, contactsError] = await Promise.all([load(), contactsRequest]);
    // When the board failed too, its own toast already reports the outage; one toast per failure.
    if (contactsError && boardLoaded) {
        showErrorToast(contactsError);
    }
}
