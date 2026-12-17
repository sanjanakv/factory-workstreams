import { el } from '../ui.js';

/**
 * Renders the Companies view.
 * @param {HTMLElement} root fresh container for this navigation (detached if the user navigates away)
 * @param {object} params route params: none
 * @returns {Promise<void>}
 */
export async function render(root, params) {
    root.append(
        el('h1', {}, 'Companies'),
        el('p', { class: 'empty-state' }, 'This view is not built yet (Workstream 4).'),
    );
}
