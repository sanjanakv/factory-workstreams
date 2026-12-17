import { getPipelineReport } from '../api.js';
import { el, formatCurrency, renderLoading, showErrorToast } from '../ui.js';
import { pageHeader, renderLoadError, stageLabel } from './common.js';

function dealCount(count) {
    return `${count} ${count === 1 ? 'deal' : 'deals'}`;
}

function statCard({ label, count, totalAmount, stage }) {
    return el('li', { class: stage ? 'stat-card' : 'stat-card stat-card-total', dataset: stage ? { stage } : null },
        el('h3', { class: 'stat-label' }, label),
        el('p', { class: 'stat-value' }, formatCurrency(totalAmount)),
        el('p', { class: 'stat-count' }, dealCount(count)),
    );
}

/**
 * Renders the Dashboard view: pipeline summary cards (count + total per stage).
 * @param {HTMLElement} root fresh container for this navigation (detached if the user navigates away)
 * @returns {Promise<void>}
 */
export async function render(root) {
    const region = el('div', { class: 'pipeline-region' });
    root.append(
        pageHeader('Dashboard'),
        el('section', { class: 'pipeline-summary', 'aria-labelledby': 'pipeline-heading' },
            el('h2', { id: 'pipeline-heading' }, 'Pipeline'),
            region,
        ),
    );

    async function load() {
        region.replaceChildren(renderLoading('Loading pipeline…'));
        let report;
        try {
            report = await getPipelineReport();
        } catch (err) {
            showErrorToast(err);
            region.replaceChildren(renderLoadError(err, load));
            return;
        }

        const cards = report.stages.map((summary) => statCard({
            label: stageLabel(summary.stage),
            count: summary.count,
            totalAmount: summary.totalAmount,
            stage: summary.stage,
        }));
        region.replaceChildren(
            el('ul', { class: 'stat-grid' },
                statCard({ label: 'All deals', count: report.totalCount, totalAmount: report.totalAmount }),
                cards,
            ),
            report.totalCount === 0
                ? el('p', { class: 'empty-state' }, 'No deals yet. ', el('a', { href: '#/deals' }, 'Add your first deal'), '.')
                : null,
        );
    }

    await load();
}
