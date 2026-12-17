/**
 * Shared UI helpers. Nothing here writes raw values through innerHTML: text always goes through
 * text nodes (el / textContent), and escapeHtml exists for the rare place that builds markup.
 *
 * Signatures are fixed by spec/ui-helpers.md.
 */

import { ApiError } from './api.js';

/**
 * Escapes &, <, >, " and ' for safe use inside HTML text or attribute values.
 * @param {unknown} value null/undefined become ''
 * @returns {string}
 */
export function escapeHtml(value) {
    if (value === null || value === undefined) {
        return '';
    }
    return String(value)
        .replace(/&/g, '&amp;')
        .replace(/</g, '&lt;')
        .replace(/>/g, '&gt;')
        .replace(/"/g, '&quot;')
        .replace(/'/g, '&#39;');
}

/**
 * Creates an element.
 * attrs: `class`, `text` (sets textContent), `dataset` (object), `on<Event>` functions
 * (e.g. onClick), booleans (true sets an empty attribute, false omits it); null/undefined are
 * skipped; anything else is set with setAttribute.
 * children: Nodes, strings/numbers (added as text nodes), arrays (flattened); null/false skipped.
 * @param {string} tag
 * @param {Record<string, any>} [attrs]
 * @param {...(Node|string|number|null|undefined|false|Array)} children
 * @returns {HTMLElement}
 */
export function el(tag, attrs = {}, ...children) {
    const node = document.createElement(tag);
    for (const [key, value] of Object.entries(attrs ?? {})) {
        if (value === null || value === undefined || value === false) {
            continue;
        }
        if (key === 'text') {
            node.textContent = String(value);
        } else if (key === 'dataset') {
            Object.assign(node.dataset, value);
        } else if (key.startsWith('on') && typeof value === 'function') {
            node.addEventListener(key.slice(2).toLowerCase(), value);
        } else if (value === true) {
            node.setAttribute(key, '');
        } else {
            node.setAttribute(key, String(value));
        }
    }
    appendChildren(node, children);
    return node;
}

function appendChildren(node, children) {
    for (const child of children) {
        if (child === null || child === undefined || child === false) {
            continue;
        }
        if (Array.isArray(child)) {
            appendChildren(node, child);
        } else if (child instanceof Node) {
            node.append(child);
        } else {
            node.append(document.createTextNode(String(child)));
        }
    }
}

/**
 * Removes all children of a node.
 * @param {Node} node
 */
export function clear(node) {
    node.replaceChildren();
}

let uidCounter = 0;
function uid(prefix) {
    uidCounter += 1;
    return `${prefix}-${uidCounter}`;
}

/* ------------------------------------------------------------------------------------------ */
/* Table                                                                                       */
/* ------------------------------------------------------------------------------------------ */

/**
 * Builds a table, or an empty state when rows is empty.
 * @param {object} options
 * @param {{header: string, key?: string, render?: (row: object) => (Node|string|number|null), className?: string}[]} options.columns
 *   cell content is render(row) if given, else row[key] as text; th/td get data-column = key,
 *   else the header slugified (e.g. "phone"), as a styling hook
 * @param {object[]} options.rows
 * @param {string} [options.emptyMessage] shown via renderEmpty when rows is empty
 * @param {string} [options.caption] visually hidden table caption for screen readers
 * @returns {HTMLElement} a wrapper element containing the table (horizontally scrollable on small screens)
 */
export function renderTable({ columns, rows, emptyMessage = 'Nothing here yet.', caption }) {
    if (!rows || rows.length === 0) {
        return renderEmpty(emptyMessage);
    }

    const columnId = (column) => column.key
        ?? (String(column.header ?? '').trim().toLowerCase().replace(/[^a-z0-9]+/g, '-') || null);
    const cell = (column, row) => {
        const content = column.render ? column.render(row) : row[column.key];
        return content === null || content === undefined ? '' : content;
    };

    const table = el('table', { class: 'table' },
        caption ? el('caption', { class: 'visually-hidden' }, caption) : null,
        el('thead', {},
            el('tr', {}, columns.map((column) =>
                el('th', { scope: 'col', class: column.className, 'data-column': columnId(column) }, column.header ?? '')))),
        el('tbody', {}, rows.map((row) =>
            el('tr', {}, columns.map((column) =>
                el('td', { class: column.className, 'data-column': columnId(column) }, cell(column, row)))))),
    );

    // Focusable so keyboard users can scroll the table horizontally on narrow screens.
    return el('div', { class: 'table-wrap', role: 'region', 'aria-label': caption || 'Table', tabindex: '0' }, table);
}

/* ------------------------------------------------------------------------------------------ */
/* Modal                                                                                       */
/* ------------------------------------------------------------------------------------------ */

const FOCUSABLE = [
    'a[href]', 'area[href]', 'button:not([disabled])', 'input:not([disabled]):not([type="hidden"])',
    'select:not([disabled])', 'textarea:not([disabled])', 'iframe', '[contenteditable="true"]',
    '[tabindex]:not([tabindex="-1"])',
].join(',');

/** Shell regions made inert while a modal is open, so focus and clicks cannot reach them. */
const SHELL_SELECTOR = '.skip-link, .app-header, #app';

/** @type {{backdrop: HTMLElement, dialog: HTMLElement, close: () => void}[]} */
const modalStack = [];

function focusableIn(container) {
    return [...container.querySelectorAll(FOCUSABLE)]
        .filter((node) => !node.closest('[hidden]') && node.getClientRects().length > 0);
}

function syncModalBackground() {
    const open = modalStack.length > 0;
    document.body.classList.toggle('modal-open', open);
    document.querySelectorAll(SHELL_SELECTOR).forEach((node) => {
        node.inert = open;
    });
    modalStack.forEach((entry, index) => {
        entry.backdrop.inert = index < modalStack.length - 1;
    });
}

document.addEventListener('keydown', (event) => {
    if (event.key === 'Escape' && modalStack.length > 0 && !event.defaultPrevented) {
        event.preventDefault();
        modalStack[modalStack.length - 1].close();
    }
});

/**
 * Opens a modal dialog in #modal-root. Closes on Escape, the close button, or a backdrop click;
 * moves focus into the dialog and restores it to the previously focused element on close.
 * @param {object} options
 * @param {string} options.title
 * @param {Node} options.content
 * @param {() => void} [options.onClose] called once after the modal closes, however it was closed
 * @returns {{element: HTMLElement, close: () => void}}
 */
export function openModal({ title, content, onClose }) {
    const host = document.getElementById('modal-root') ?? document.body;
    const previouslyFocused = document.activeElement;
    const titleId = uid('modal-title');

    const body = el('div', { class: 'modal-body' }, content);
    const dialog = el('div', {
        class: 'modal', role: 'dialog', 'aria-modal': 'true', 'aria-labelledby': titleId, tabindex: '-1',
    },
    el('div', { class: 'modal-header' },
        el('h2', { class: 'modal-title', id: titleId }, title),
        el('button', {
            type: 'button', class: 'modal-close', 'aria-label': 'Close dialog', onClick: () => close(),
        }, el('span', { 'aria-hidden': 'true' }, '×'))),
    body);
    const backdrop = el('div', { class: 'modal-backdrop' }, dialog);

    let closed = false;
    const entry = { backdrop, dialog, close };

    function close() {
        if (closed) {
            return;
        }
        closed = true;
        const index = modalStack.indexOf(entry);
        const wasTop = index === modalStack.length - 1;
        if (index >= 0) {
            modalStack.splice(index, 1);
        }
        backdrop.remove();
        syncModalBackground();

        if (wasTop) {
            const top = modalStack[modalStack.length - 1];
            if (previouslyFocused instanceof HTMLElement && previouslyFocused.isConnected
                && previouslyFocused !== document.body && !previouslyFocused.closest('[inert]')) {
                previouslyFocused.focus({ preventScroll: true });
            } else if (top) {
                top.dialog.focus({ preventScroll: true });
            } else {
                document.getElementById('app')?.focus({ preventScroll: true });
            }
        }

        if (typeof onClose === 'function') {
            try {
                onClose();
            } catch (err) {
                console.error(err);
            }
        }
    }

    dialog.addEventListener('keydown', (event) => {
        if (event.key !== 'Tab') {
            return;
        }
        const items = focusableIn(dialog);
        if (items.length === 0) {
            event.preventDefault();
            dialog.focus();
            return;
        }
        const first = items[0];
        const last = items[items.length - 1];
        const active = document.activeElement;
        if (event.shiftKey && (active === first || active === dialog || !dialog.contains(active))) {
            event.preventDefault();
            last.focus();
        } else if (!event.shiftKey && (active === last || !dialog.contains(active))) {
            event.preventDefault();
            first.focus();
        }
    });

    // Only a press that starts and ends on the backdrop closes, so drag-selecting text inside the
    // dialog and releasing outside does not.
    let pressStartedOnBackdrop = false;
    backdrop.addEventListener('pointerdown', (event) => {
        pressStartedOnBackdrop = event.target === backdrop;
    });
    backdrop.addEventListener('click', (event) => {
        if (pressStartedOnBackdrop && event.target === backdrop) {
            close();
        }
        pressStartedOnBackdrop = false;
    });

    modalStack.push(entry);
    host.append(backdrop);
    syncModalBackground();

    const initial = body.querySelector('[autofocus]') ?? focusableIn(body)[0] ?? dialog;
    initial.focus();

    return { element: dialog, close };
}

/** Closes the topmost open modal, if any. */
export function closeModal() {
    modalStack[modalStack.length - 1]?.close();
}

/** Closes every open modal, topmost first (the router calls this on navigation). */
export function closeAllModals() {
    while (modalStack.length > 0) {
        modalStack[modalStack.length - 1].close();
    }
}

/* ------------------------------------------------------------------------------------------ */
/* Form                                                                                        */
/* ------------------------------------------------------------------------------------------ */

function buildControl(field, id, initial) {
    const type = field.type ?? 'text';
    const value = initial === null || initial === undefined ? '' : String(initial);
    const common = {
        id, name: field.name, required: Boolean(field.required), placeholder: field.placeholder,
    };

    if (type === 'textarea') {
        const textarea = el('textarea', { ...common, rows: '4' });
        textarea.value = value;
        return textarea;
    }

    if (type === 'select') {
        const options = field.options ?? [];
        const hasBlank = options.some((option) => String(option.value) === '');
        const select = el('select', { ...common, placeholder: null },
            hasBlank ? null : el('option', { value: '' },
                field.placeholder ?? (field.required ? 'Select…' : 'None')),
            options.map((option) => el('option', { value: String(option.value) }, option.label)));
        select.value = value;
        if (select.value !== value) {
            select.value = '';
        }
        return select;
    }

    const input = el('input', {
        ...common,
        type,
        min: field.min,
        // Without an explicit step a number input only accepts integers, which would reject amounts like 10.50.
        step: type === 'number' ? (field.step ?? 'any') : field.step,
        inputmode: type === 'number' ? 'decimal' : null,
        autocomplete: type === 'email' ? 'email' : type === 'tel' ? 'tel' : null,
    });
    input.value = value;
    return input;
}

function readValue(field, control) {
    const type = field.type ?? 'text';
    const raw = control.value;
    if (type === 'select') {
        return raw === '' ? null : raw;
    }
    const trimmed = raw.trim();
    if (type === 'number') {
        return trimmed === '' ? null : Number(trimmed);
    }
    return trimmed === '' ? null : trimmed;
}

/**
 * Builds a form with a label and an error slot per field.
 *
 * Field types: text, email, tel, url, number, textarea, select. Values collected on submit:
 * trimmed strings, '' becomes null; number fields become a Number (or null when empty);
 * select values are strings (or null for an empty value), so convert ids with Number().
 * A select gets an empty first option ('None', or 'Select…' when required, or the field's
 * placeholder) unless its options already contain one with value ''.
 *
 * On submit: runs the browser's constraint checks (required, email, url, min) and shows failures
 * next to the fields without calling onSubmit; otherwise clears errors, calls setBusy(true),
 * awaits onSubmit(values), then setBusy(false).
 * If onSubmit rejects with an ApiError whose fieldErrors is non-empty, those are shown next to
 * the matching fields (unmatched ones go to the form-level error); any other rejection is
 * shown with showErrorToast.
 *
 * @param {object} options
 * @param {{name: string, label: string, type?: string, required?: boolean, placeholder?: string,
 *          min?: number, step?: number|string, options?: {value: string|number, label: string}[]}[]} options.fields
 * @param {Record<string, any>} [options.values] initial values by field name
 * @param {string} [options.submitLabel] default 'Save'
 * @param {(values: Record<string, any>) => Promise<void>|void} options.onSubmit
 * @param {() => void} [options.onCancel] when given, a Cancel button is rendered
 * @returns {{form: HTMLFormElement, setErrors: (errors: Record<string, string>) => void,
 *            clearErrors: () => void, setBusy: (busy: boolean) => void}}
 */
export function renderForm({ fields, values = {}, submitLabel = 'Save', onSubmit, onCancel }) {
    const formId = uid('form');
    /** @type {Map<string, {field: object, control: HTMLElement, error: HTMLElement}>} */
    const entries = new Map();
    let busy = false;

    const formError = el('div', { class: 'form-error', role: 'alert', hidden: true });
    const submitButton = el('button', { type: 'submit', class: 'btn btn-primary' }, submitLabel);
    const cancelButton = onCancel
        ? el('button', { type: 'button', class: 'btn btn-secondary', onClick: () => onCancel() }, 'Cancel')
        : null;

    const fieldNodes = fields.map((field) => {
        const id = `${formId}-${field.name}`;
        const control = buildControl(field, id, values?.[field.name]);
        const error = el('p', { class: 'field-error', id: `${id}-error`, hidden: true });
        control.addEventListener('input', () => clearFieldError(field.name));
        entries.set(field.name, { field, control, error });
        return el('div', { class: `form-field form-field-${field.type ?? 'text'}`, dataset: { field: field.name } },
            el('label', { class: 'form-label', for: id },
                field.label,
                field.required ? el('span', { class: 'required-mark', 'aria-hidden': 'true' }, ' *') : null),
            control,
            error);
    });

    const form = el('form', { class: 'form', novalidate: true },
        formError,
        el('div', { class: 'form-fields' }, fieldNodes),
        el('div', { class: 'form-actions' }, cancelButton, submitButton));

    function clearFieldError(name) {
        const entry = entries.get(name);
        if (!entry) {
            return;
        }
        entry.error.textContent = '';
        entry.error.hidden = true;
        entry.control.removeAttribute('aria-invalid');
        entry.control.removeAttribute('aria-describedby');
    }

    function clearErrors() {
        for (const name of entries.keys()) {
            clearFieldError(name);
        }
        formError.replaceChildren();
        formError.hidden = true;
    }

    function setErrors(errors) {
        clearErrors();
        const unmatched = [];
        let firstInvalid = null;
        for (const [name, message] of Object.entries(errors ?? {})) {
            const entry = entries.get(name);
            if (!entry) {
                unmatched.push(`${name}: ${message}`);
                continue;
            }
            entry.error.textContent = String(message);
            entry.error.hidden = false;
            entry.control.setAttribute('aria-invalid', 'true');
            entry.control.setAttribute('aria-describedby', entry.error.id);
            firstInvalid ??= entry.control;
        }
        if (unmatched.length > 0) {
            formError.replaceChildren(...unmatched.map((line) => el('p', {}, line)));
            formError.hidden = false;
        }
        if (form.isConnected) {
            (firstInvalid ?? (unmatched.length > 0 ? formError : null))?.focus?.();
        }
    }

    function setBusy(value) {
        busy = Boolean(value);
        // aria-disabled instead of disabled: disabling the focused button would drop focus out of a modal.
        submitButton.setAttribute('aria-disabled', String(busy));
        submitButton.classList.toggle('is-busy', busy);
        if (cancelButton) {
            cancelButton.setAttribute('aria-disabled', String(busy));
        }
        form.setAttribute('aria-busy', String(busy));
    }

    function clientErrors(collected) {
        const errors = {};
        for (const [name, { field, control }] of entries) {
            if (field.required && collected[name] === null) {
                errors[name] = 'This field is required.';
            } else if (!control.checkValidity()) {
                errors[name] = control.validationMessage || 'This value is not valid.';
            }
        }
        return errors;
    }

    if (cancelButton) {
        cancelButton.addEventListener('click', (event) => {
            if (busy) {
                event.stopImmediatePropagation();
            }
        }, { capture: true });
    }

    form.addEventListener('submit', async (event) => {
        event.preventDefault();
        if (busy) {
            return;
        }
        clearErrors();
        const collected = {};
        for (const [name, { field, control }] of entries) {
            collected[name] = readValue(field, control);
        }
        const errors = clientErrors(collected);
        if (Object.keys(errors).length > 0) {
            setErrors(errors);
            return;
        }

        setBusy(true);
        try {
            await onSubmit(collected);
        } catch (err) {
            if (err && err.fieldErrors && Object.keys(err.fieldErrors).length > 0) {
                setErrors(err.fieldErrors);
            } else {
                showErrorToast(err);
            }
        } finally {
            setBusy(false);
        }
    });

    return { form, setErrors, clearErrors, setBusy };
}

/* ------------------------------------------------------------------------------------------ */
/* Toasts                                                                                      */
/* ------------------------------------------------------------------------------------------ */

const TOAST_TYPES = ['info', 'success', 'error'];
const TOAST_ICONS = { info: 'i', success: '✓', error: '!' };
const MAX_TOASTS = 4;

/**
 * Shows a toast in #toast-region that disappears after `timeout` ms.
 * @param {string} message
 * @param {'info'|'success'|'error'} [type]
 * @param {{timeout?: number}} [options] default 4000
 */
export function showToast(message, type = 'info', { timeout = 4000 } = {}) {
    const region = document.getElementById('toast-region');
    if (!region) {
        return;
    }
    const kind = TOAST_TYPES.includes(type) ? type : 'info';
    let timer = null;

    const dismiss = () => {
        clearTimeout(timer);
        toast.remove();
    };
    const start = () => {
        clearTimeout(timer);
        if (timeout > 0) {
            timer = setTimeout(dismiss, timeout);
        }
    };

    const toast = el('div', { class: `toast toast-${kind}` },
        el('span', { class: 'toast-icon', 'aria-hidden': 'true' }, TOAST_ICONS[kind]),
        el('p', { class: 'toast-message' }, message ?? ''),
        el('button', {
            type: 'button', class: 'toast-close', 'aria-label': 'Dismiss notification', onClick: dismiss,
        }, el('span', { 'aria-hidden': 'true' }, '×')));

    // Pause while the user is reading or interacting with the toast.
    toast.addEventListener('mouseenter', () => clearTimeout(timer));
    toast.addEventListener('mouseleave', start);
    toast.addEventListener('focusin', () => clearTimeout(timer));
    toast.addEventListener('focusout', start);

    region.append(toast);
    while (region.children.length > MAX_TOASTS) {
        region.firstElementChild.remove();
    }
    start();
}

/**
 * Shows an error toast for any error: ApiError detail/title (404, 409, network, ...) or a
 * generic message for anything else.
 * @param {unknown} error
 */
export function showErrorToast(error) {
    const generic = 'Something went wrong. Please try again.';
    let message = generic;
    if (error instanceof ApiError) {
        message = error.message || generic;
        const fieldMessages = Object.entries(error.fieldErrors ?? {}).map(([field, text]) => `${field}: ${text}`);
        if (fieldMessages.length > 0) {
            message = `${message} (${fieldMessages.join('; ')})`;
        }
    } else {
        console.error(error);
    }
    showToast(message, 'error', { timeout: 6000 });
}

/* ------------------------------------------------------------------------------------------ */
/* States                                                                                      */
/* ------------------------------------------------------------------------------------------ */

/**
 * Loading indicator for a list or page area.
 * @param {string} [message]
 * @returns {HTMLElement}
 */
export function renderLoading(message = 'Loading…') {
    return el('p', { class: 'loading-state', role: 'status' }, message);
}

/**
 * Empty-state message for a list with no items.
 * @param {string} [message]
 * @returns {HTMLElement}
 */
export function renderEmpty(message = 'Nothing here yet.') {
    return el('p', { class: 'empty-state' }, message);
}

/**
 * Modal confirmation dialog. Escape or Cancel resolves false.
 * @param {object} options
 * @param {string} options.title
 * @param {string} options.message
 * @param {string} [options.confirmLabel] default 'Delete'
 * @param {boolean} [options.danger] style the confirm button as destructive; default true
 * @returns {Promise<boolean>}
 */
export function confirmDialog({ title, message, confirmLabel = 'Delete', danger = true }) {
    return new Promise((resolve) => {
        let confirmed = false;
        const messageId = uid('confirm-message');
        const cancelButton = el('button', {
            type: 'button', class: 'btn btn-secondary', onClick: () => modal.close(),
        }, 'Cancel');
        const confirmButton = el('button', {
            type: 'button',
            class: `btn ${danger ? 'btn-danger' : 'btn-primary'}`,
            onClick: () => {
                confirmed = true;
                modal.close();
            },
        }, confirmLabel);

        const content = el('div', { class: 'confirm-dialog' },
            el('p', { class: 'confirm-message', id: messageId }, message),
            el('div', { class: 'form-actions' }, cancelButton, confirmButton));

        const modal = openModal({ title, content, onClose: () => resolve(confirmed) });
        modal.element.setAttribute('role', 'alertdialog');
        modal.element.setAttribute('aria-describedby', messageId);
        modal.element.classList.add('modal-sm');
        // Destructive actions start on Cancel so a stray Enter does not delete anything.
        (danger ? cancelButton : confirmButton).focus();
    });
}

/* ------------------------------------------------------------------------------------------ */
/* Formatting                                                                                  */
/* ------------------------------------------------------------------------------------------ */

const currencyFormat = new Intl.NumberFormat('en-US', { style: 'currency', currency: 'USD' });

/**
 * Formats an amount as currency (USD, en-US), e.g. 1234.5 -> "$1,234.50".
 * @param {number|string|null} amount
 * @returns {string}
 */
export function formatCurrency(amount) {
    return currencyFormat.format(Number(amount ?? 0));
}

/**
 * Formats an ISO-8601 timestamp for display in the user's locale.
 * @param {string|null} iso
 * @returns {string} '' for null
 */
export function formatDate(iso) {
    if (!iso) {
        return '';
    }
    return new Date(iso).toLocaleString(undefined, { dateStyle: 'medium', timeStyle: 'short' });
}

/**
 * Returns a debounced version of fn that runs `wait` ms after the last call.
 * @template {(...args: any[]) => void} F
 * @param {F} fn
 * @param {number} [wait] default 300
 * @returns {F}
 */
export function debounce(fn, wait = 300) {
    let timer;
    return (...args) => {
        clearTimeout(timer);
        timer = setTimeout(() => fn(...args), wait);
    };
}
