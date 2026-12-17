/**
 * Fetch wrapper for the CRM REST API under /api/v1.
 *
 * Every function returns a Promise that resolves with the parsed JSON body (undefined for 204)
 * and rejects with an {@link ApiError}. Field names match the JSON shapes in spec/service-api.md.
 */

const BASE_URL = '/api/v1';

/** Deal stages in pipeline order. */
export const STAGES = Object.freeze(['LEAD', 'QUALIFIED', 'PROPOSAL', 'WON', 'LOST']);

/**
 * Error thrown for any failed request. Built from the RFC 7807 ProblemDetail body when present.
 */
export class ApiError extends Error {
    /**
     * @param {object} init
     * @param {number} init.status HTTP status; 0 when the server could not be reached
     * @param {string} [init.title] ProblemDetail title
     * @param {string} [init.detail] ProblemDetail detail
     * @param {Record<string, string>} [init.fieldErrors] ProblemDetail "errors" map (field -> message)
     * @param {object|null} [init.problem] the raw ProblemDetail body, if any
     */
    constructor({ status, title = '', detail = '', fieldErrors = {}, problem = null }) {
        super(detail || title || `Request failed (${status})`);
        this.name = 'ApiError';
        /** @type {number} */
        this.status = status;
        /** @type {string} */
        this.title = title;
        /** @type {string} */
        this.detail = detail;
        /** @type {Record<string, string>} */
        this.fieldErrors = fieldErrors;
        /** @type {object|null} */
        this.problem = problem;
    }

    /** True for a 400 that carries per-field messages. */
    get isValidation() {
        return this.status === 400 && Object.keys(this.fieldErrors).length > 0;
    }

    get isNotFound() {
        return this.status === 404;
    }

    get isConflict() {
        return this.status === 409;
    }

    get isNetworkError() {
        return this.status === 0;
    }
}

/**
 * Sends a JSON request to /api/v1.
 * @param {'GET'|'POST'|'PUT'|'PATCH'|'DELETE'} method
 * @param {string} path path below /api/v1, starting with "/", including any query string
 * @param {unknown} [body] serialized as JSON when given
 * @returns {Promise<any>} parsed JSON, or undefined for an empty body (204)
 * @throws {ApiError}
 */
export async function request(method, path, body) {
    const init = { method, headers: { Accept: 'application/json, application/problem+json' } };
    if (body !== undefined) {
        init.headers['Content-Type'] = 'application/json';
        init.body = JSON.stringify(body);
    }

    let response;
    try {
        response = await fetch(BASE_URL + path, init);
    } catch {
        throw new ApiError({
            status: 0,
            title: 'Network error',
            detail: 'Could not reach the server. Check your connection and try again.',
        });
    }

    const text = response.status === 204 ? '' : await response.text();
    let data;
    if (text) {
        try {
            data = JSON.parse(text);
        } catch {
            data = undefined;
        }
    }

    if (!response.ok) {
        const problem = data && typeof data === 'object' ? data : null;
        const errors = problem && problem.errors && typeof problem.errors === 'object' ? problem.errors : {};
        throw new ApiError({
            status: response.status,
            title: problem?.title || response.statusText || `HTTP ${response.status}`,
            detail: problem?.detail || '',
            fieldErrors: errors,
            problem,
        });
    }
    return data;
}

function query(params) {
    const search = new URLSearchParams();
    for (const [key, value] of Object.entries(params)) {
        if (value !== undefined && value !== null && value !== '') {
            search.append(key, String(value));
        }
    }
    const qs = search.toString();
    return qs ? `?${qs}` : '';
}

const id = (value) => encodeURIComponent(String(value));

// Companies
/** @returns {Promise<object[]>} */
export const listCompanies = () => request('GET', '/companies');
/** @param {number} companyId */
export const getCompany = (companyId) => request('GET', `/companies/${id(companyId)}`);
/** @param {{name: string, industry?: string|null, website?: string|null}} data */
export const createCompany = (data) => request('POST', '/companies', data);
/** @param {number} companyId @param {{name: string, industry?: string|null, website?: string|null}} data */
export const updateCompany = (companyId, data) => request('PUT', `/companies/${id(companyId)}`, data);
/** @param {number} companyId */
export const deleteCompany = (companyId) => request('DELETE', `/companies/${id(companyId)}`);

// Contacts
/** @param {string} [search] matches first/last name or email, case-insensitive */
export const listContacts = (search) => request('GET', `/contacts${query({ search })}`);
/** @param {number} contactId */
export const getContact = (contactId) => request('GET', `/contacts/${id(contactId)}`);
/** @param {{firstName: string, lastName: string, email: string, phone?: string|null, companyId?: number|null}} data */
export const createContact = (data) => request('POST', '/contacts', data);
/** @param {number} contactId @param {object} data same shape as createContact */
export const updateContact = (contactId, data) => request('PUT', `/contacts/${id(contactId)}`, data);
/** @param {number} contactId */
export const deleteContact = (contactId) => request('DELETE', `/contacts/${id(contactId)}`);
/** @param {number} contactId @returns {Promise<object[]>} notes, newest first */
export const listContactNotes = (contactId) => request('GET', `/contacts/${id(contactId)}/notes`);

// Deals
/** @param {{stage?: string, contactId?: number}} [filters] */
export const listDeals = (filters = {}) =>
    request('GET', `/deals${query({ stage: filters.stage, contactId: filters.contactId })}`);
/** @param {number} dealId */
export const getDeal = (dealId) => request('GET', `/deals/${id(dealId)}`);
/** @param {{title: string, amount: number, stage?: string|null, contactId: number}} data */
export const createDeal = (data) => request('POST', '/deals', data);
/** @param {number} dealId @param {object} data same shape as createDeal */
export const updateDeal = (dealId, data) => request('PUT', `/deals/${id(dealId)}`, data);
/** @param {number} dealId @param {string} stage one of STAGES */
export const updateDealStage = (dealId, stage) => request('PATCH', `/deals/${id(dealId)}/stage`, { stage });
/** @param {number} dealId */
export const deleteDeal = (dealId) => request('DELETE', `/deals/${id(dealId)}`);

// Notes
export const listNotes = () => request('GET', '/notes');
/** @param {number} noteId */
export const getNote = (noteId) => request('GET', `/notes/${id(noteId)}`);
/** @param {{contactId: number, body: string}} data */
export const createNote = (data) => request('POST', '/notes', data);
/** @param {number} noteId @param {{contactId: number, body: string}} data */
export const updateNote = (noteId, data) => request('PUT', `/notes/${id(noteId)}`, data);
/** @param {number} noteId */
export const deleteNote = (noteId) => request('DELETE', `/notes/${id(noteId)}`);

// Reports
/** @returns {Promise<{stages: {stage: string, count: number, totalAmount: number}[], totalCount: number, totalAmount: number}>} */
export const getPipelineReport = () => request('GET', '/reports/pipeline');
