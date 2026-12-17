import { ApiError } from '../api.js';
import { el, openModal, renderForm } from '../ui.js';

const STAGE_LABELS = Object.freeze({
    LEAD: 'Lead',
    QUALIFIED: 'Qualified',
    PROPOSAL: 'Proposal',
    WON: 'Won',
    LOST: 'Lost',
});

/** Human label for a deal stage, e.g. 'PROPOSAL' -> 'Proposal'. */
export function stageLabel(stage) {
    return STAGE_LABELS[stage] ?? String(stage ?? '');
}

/** "First Last" for a contact. */
export function fullName(contact) {
    return [contact.firstName, contact.lastName].filter(Boolean).join(' ');
}

/** Sorts contacts by display name, in place, and returns them. */
export function sortByName(contacts) {
    return contacts.sort((a, b) => fullName(a).localeCompare(fullName(b)));
}

/**
 * A button that never submits a form.
 * @param {string} label visible text
 * @param {(event: Event) => void} onClick
 * @param {{variant?: 'primary'|'secondary'|'danger', small?: boolean, ariaLabel?: string}} [options]
 */
export function button(label, onClick, { variant = 'secondary', small = false, ariaLabel } = {}) {
    const classes = ['btn', `btn-${variant}`];
    if (small) {
        classes.push('btn-small');
    }
    return el('button', { type: 'button', class: classes.join(' '), 'aria-label': ariaLabel, onClick }, label);
}

/** Page heading with optional action buttons on the right. */
export function pageHeader(title, ...actions) {
    return el('div', { class: 'page-header' },
        el('h1', {}, title),
        actions.length ? el('div', { class: 'page-actions' }, actions) : null,
    );
}

/** Inline error for a list or page area that failed to load, with an optional retry button. */
export function renderLoadError(error, onRetry) {
    const reason = error instanceof ApiError ? error.message : 'Something went wrong.';
    return el('div', { class: 'error-state', role: 'alert' },
        el('p', {}, `Could not load this data. ${reason}`),
        onRetry ? button('Try again', onRetry, { small: true }) : null,
    );
}

/** Badge showing a deal stage; `data-stage` lets the stylesheet colour it. */
export function stageBadge(stage) {
    return el('span', { class: 'stage-badge', dataset: { stage } }, stageLabel(stage));
}

/** Returns the URL when it is http(s), else null, so user input never becomes a javascript: link. */
export function safeHttpUrl(url) {
    return typeof url === 'string' && /^https?:\/\//i.test(url) ? url : null;
}

/** Placeholder text for an empty optional value. */
export function orDash(value) {
    return value === null || value === undefined || value === '' ? '—' : String(value);
}

/**
 * Opens a modal holding a form. The modal closes after onSubmit resolves; when it rejects,
 * renderForm shows the field errors (or a toast) and the modal stays open.
 * @param {{title: string, fields: object[], values?: object, submitLabel?: string,
 *          onSubmit: (values: object) => Promise<void>}} options
 */
export function openFormModal({ title, fields, values, submitLabel, onSubmit }) {
    let modal = null;
    const { form } = renderForm({
        fields,
        values,
        submitLabel,
        onSubmit: async (submitted) => {
            await onSubmit(submitted);
            modal?.close();
        },
        onCancel: () => modal?.close(),
    });
    modal = openModal({ title, content: form });
    return modal;
}
