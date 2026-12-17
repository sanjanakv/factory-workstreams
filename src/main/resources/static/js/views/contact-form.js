import { createContact, listCompanies, updateContact } from '../api.js';
import { showErrorToast, showToast } from '../ui.js';
import { fullName, openFormModal } from './common.js';

/**
 * Opens the add/edit contact modal. Companies are fetched fresh so new ones show up.
 * @param {{contact?: object|null, onSaved?: (saved: object) => void}} options
 */
export async function openContactModal({ contact = null, onSaved } = {}) {
    let companies;
    try {
        companies = await listCompanies();
    } catch (err) {
        showErrorToast(err);
        return;
    }
    companies.sort((a, b) => a.name.localeCompare(b.name));

    const editing = contact !== null;
    openFormModal({
        title: editing ? `Edit ${fullName(contact)}` : 'Add contact',
        submitLabel: editing ? 'Save changes' : 'Add contact',
        fields: [
            { name: 'firstName', label: 'First name', required: true },
            { name: 'lastName', label: 'Last name', required: true },
            { name: 'email', label: 'Email', type: 'email', required: true },
            { name: 'phone', label: 'Phone', type: 'tel' },
            {
                name: 'companyId',
                label: 'Company',
                type: 'select',
                options: [
                    { value: '', label: 'No company' },
                    ...companies.map((company) => ({ value: String(company.id), label: company.name })),
                ],
            },
        ],
        values: editing
            ? {
                firstName: contact.firstName,
                lastName: contact.lastName,
                email: contact.email,
                phone: contact.phone,
                companyId: contact.companyId === null || contact.companyId === undefined ? '' : String(contact.companyId),
            }
            : {},
        onSubmit: async (values) => {
            const data = {
                firstName: values.firstName,
                lastName: values.lastName,
                email: values.email,
                phone: values.phone,
                companyId: values.companyId ? Number(values.companyId) : null,
            };
            const saved = editing ? await updateContact(contact.id, data) : await createContact(data);
            showToast(editing ? `Saved ${fullName(saved)}.` : `Added ${fullName(saved)}.`, 'success');
            onSaved?.(saved);
        },
    });
}
