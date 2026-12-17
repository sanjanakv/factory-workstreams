/**
 * Shared UI helpers. Nothing here writes raw values through innerHTML: text always goes through
 * text nodes (el / textContent), and escapeHtml exists for the rare place that builds markup.
 *
 * Signatures are fixed by spec/ui-helpers.md; Workstream 3 implements the stubbed bodies.
 */

function notImplemented(name) {
    throw new Error(`ui.${name} is not implemented yet (Workstream 3)`);
}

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

/**
 * Builds a table, or an empty state when rows is empty.
 * @param {object} options
 * @param {{header: string, key?: string, render?: (row: object) => (Node|string|number|null), className?: string}[]} options.columns
 *   cell content is render(row) if given, else row[key] as text
 * @param {object[]} options.rows
 * @param {string} [options.emptyMessage] shown via renderEmpty when rows is empty
 * @param {string} [options.caption] visually hidden table caption for screen readers
 * @returns {HTMLElement} a wrapper element containing the table (horizontally scrollable on small screens)
 */
export function renderTable({ columns, rows, emptyMessage = 'Nothing here yet.', caption }) {
    return notImplemented('renderTable');
}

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
    return notImplemented('openModal');
}

/** Closes the topmost open modal, if any. */
export function closeModal() {
    return notImplemented('closeModal');
}

/**
 * Builds a form with a label and an error slot per field.
 *
 * Field types: text, email, tel, url, number, textarea, select. Values collected on submit:
 * trimmed strings, '' becomes null; number fields become a Number (or null when empty);
 * select values are strings (or null for an empty value), so convert ids with Number().
 *
 * On submit: clears errors, calls setBusy(true), awaits onSubmit(values), then setBusy(false).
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
    return notImplemented('renderForm');
}

/**
 * Shows a toast in #toast-region that disappears after `timeout` ms.
 * @param {string} message
 * @param {'info'|'success'|'error'} [type]
 * @param {{timeout?: number}} [options] default 4000
 */
export function showToast(message, type = 'info', { timeout = 4000 } = {}) {
    return notImplemented('showToast');
}

/**
 * Shows an error toast for any error: ApiError detail/title (404, 409, network, ...) or a
 * generic message for anything else.
 * @param {unknown} error
 */
export function showErrorToast(error) {
    return notImplemented('showErrorToast');
}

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
    return notImplemented('confirmDialog');
}

/**
 * Formats an amount as currency (USD, en-US), e.g. 1234.5 -> "$1,234.50".
 * @param {number|string|null} amount
 * @returns {string}
 */
export function formatCurrency(amount) {
    return new Intl.NumberFormat('en-US', { style: 'currency', currency: 'USD' }).format(Number(amount ?? 0));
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
