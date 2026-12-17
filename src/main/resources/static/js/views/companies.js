import { createCompany, deleteCompany, listCompanies, updateCompany } from '../api.js';
import { confirmDialog, el, formatDate, renderLoading, renderTable, showErrorToast, showToast } from '../ui.js';
import { button, openFormModal, orDash, pageHeader, renderLoadError, safeHttpUrl } from './common.js';

const FIELDS = [
    { name: 'name', label: 'Name', required: true },
    { name: 'industry', label: 'Industry' },
    { name: 'website', label: 'Website', type: 'url', placeholder: 'https://example.com' },
];

function websiteCell(company) {
    const url = safeHttpUrl(company.website);
    if (url) {
        return el('a', { href: url, target: '_blank', rel: 'noopener noreferrer' }, url);
    }
    return orDash(company.website);
}

/**
 * Renders the Companies view: table with add/edit modal and delete.
 * @param {HTMLElement} root fresh container for this navigation (detached if the user navigates away)
 * @returns {Promise<void>}
 */
export async function render(root) {
    const listRegion = el('div', { class: 'list-region' });
    const addButton = button('Add company', () => openCompanyModal(null), { variant: 'primary' });
    root.append(
        pageHeader('Companies', addButton),
        listRegion,
    );

    async function load() {
        listRegion.replaceChildren(renderLoading('Loading companies…'));
        let companies;
        try {
            companies = await listCompanies();
        } catch (err) {
            showErrorToast(err);
            listRegion.replaceChildren(renderLoadError(err, load));
            return;
        }
        listRegion.replaceChildren(renderTable({
            caption: 'Companies',
            emptyMessage: 'No companies yet. Add your first company.',
            rows: companies,
            columns: [
                { header: 'Name', key: 'name' },
                { header: 'Industry', render: (c) => orDash(c.industry) },
                { header: 'Website', render: websiteCell },
                { header: 'Added', render: (c) => formatDate(c.createdAt) },
                {
                    header: 'Actions',
                    className: 'table-actions',
                    render: (c) => el('div', { class: 'row-actions' },
                        button('Edit', () => openCompanyModal(c), { small: true, ariaLabel: `Edit ${c.name}` }),
                        button('Delete', () => remove(c), { small: true, variant: 'danger', ariaLabel: `Delete ${c.name}` }),
                    ),
                },
            ],
        }));
    }

    function openCompanyModal(company) {
        const editing = company !== null;
        openFormModal({
            title: editing ? `Edit ${company.name}` : 'Add company',
            submitLabel: editing ? 'Save changes' : 'Add company',
            fields: FIELDS,
            values: editing ? { name: company.name, industry: company.industry, website: company.website } : {},
            onSubmit: async (values) => {
                const saved = editing ? await updateCompany(company.id, values) : await createCompany(values);
                showToast(editing ? `Saved ${saved.name}.` : `Added ${saved.name}.`, 'success');
                await load();
            },
        });
    }

    async function remove(company) {
        const confirmed = await confirmDialog({
            title: 'Delete company',
            message: `Delete ${company.name}? This cannot be undone.`,
        });
        if (!confirmed) {
            return;
        }
        try {
            await deleteCompany(company.id);
            showToast(`Deleted ${company.name}.`, 'success');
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

    await load();
}
