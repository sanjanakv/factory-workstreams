import { el } from '../ui.js';

/**
 * Renders the Contact view.
 * @param {HTMLElement} root fresh container for this navigation (detached if the user navigates away)
 * @param {object} params route params: {id: number} from #/contacts/:id
 * @returns {Promise<void>}
 */
export async function render(root, params) {
    root.append(
        el('h1', {}, 'Contact'),
        el('p', { class: 'empty-state' }, 'This view is not built yet (Workstream 4).'),
    );
}
