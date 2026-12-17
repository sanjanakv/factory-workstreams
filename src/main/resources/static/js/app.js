import { closeAllModals, el } from './ui.js';
import * as dashboard from './views/dashboard.js';
import * as contacts from './views/contacts.js';
import * as contactDetail from './views/contact-detail.js';
import * as companies from './views/companies.js';
import * as deals from './views/deals.js';

/**
 * Hash routes. Each view module exports `render(root, params)`.
 * `root` is a fresh element created for this navigation; if the user navigates away before an
 * async render finishes, `root` is detached, so late writes to it are harmless.
 */
const routes = [
    { pattern: /^\/dashboard$/, view: dashboard, nav: 'dashboard', title: 'Dashboard' },
    { pattern: /^\/contacts$/, view: contacts, nav: 'contacts', title: 'Contacts' },
    { pattern: /^\/contacts\/(\d+)$/, view: contactDetail, nav: 'contacts', title: 'Contact',
        params: (m) => ({ id: Number(m[1]) }) },
    { pattern: /^\/companies$/, view: companies, nav: 'companies', title: 'Companies' },
    { pattern: /^\/deals$/, view: deals, nav: 'deals', title: 'Deals' },
];

const DEFAULT_ROUTE = '#/dashboard';

function currentPath() {
    return location.hash.replace(/^#/, '').replace(/(.)\/+$/, '$1');
}

function setActiveNav(nav) {
    document.querySelectorAll('[data-nav]').forEach((link) => {
        if (link.dataset.nav === nav) {
            link.setAttribute('aria-current', 'page');
        } else {
            link.removeAttribute('aria-current');
        }
    });
}

async function handleRoute({ focus = false } = {}) {
    const path = currentPath();
    if (path === '' || path === '/') {
        location.replace(DEFAULT_ROUTE);
        return;
    }

    closeAllModals();
    const outlet = document.getElementById('app');
    const root = el('div', { class: 'view' });
    outlet.replaceChildren(root);

    let match = null;
    let route = null;
    for (const candidate of routes) {
        match = path.match(candidate.pattern);
        if (match) {
            route = candidate;
            break;
        }
    }

    if (!route) {
        setActiveNav(null);
        document.title = 'Not found · CRM';
        root.classList.add('not-found');
        root.append(
            el('h1', {}, 'Page not found'),
            el('p', {}, el('a', { href: DEFAULT_ROUTE }, 'Go to the dashboard')),
        );
        return;
    }

    setActiveNav(route.nav);
    document.title = `${route.title} · CRM`;
    if (focus) {
        window.scrollTo(0, 0);
        outlet.focus({ preventScroll: true });
    }

    try {
        await route.view.render(root, route.params ? route.params(match) : {});
    } catch (err) {
        console.error(err);
        if (root.isConnected) {
            root.replaceChildren(el('p', { class: 'error-state', role: 'alert' },
                'Something went wrong while loading this page.'));
        }
    }
}

// The skip link targets #app, which would otherwise change the hash and trigger the router.
document.querySelector('.skip-link')?.addEventListener('click', (event) => {
    event.preventDefault();
    document.getElementById('app')?.focus();
});

window.addEventListener('hashchange', () => handleRoute({ focus: true }));
handleRoute();
