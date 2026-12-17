import axios from 'axios';

export const api = axios.create({
  baseURL: import.meta.env.VITE_API_BASE_URL || '/api',
  headers: { Accept: 'application/json', 'X-Evento-Request': 'web' }
});
export const basic = (email, password) => {
  const bytes = new TextEncoder().encode(email + ':' + password);
  return 'Basic ' + btoa(String.fromCharCode(...bytes));
};
export const problem = error => error.response?.data?.message || error.message || 'The request could not be completed.';
export const get = (path, params, signal) => api.get(path, { params, signal }).then(result => result.data);
export async function all(path, params) {
  const results = [];
  const size = 100;
  for (let page = 0; ; page++) {
    const items = await get(path, { ...params, page, size });
    results.push(...items);
    if (items.length < size) return results;
  }
}
export const currency = import.meta.env.VITE_EVENTO_CURRENCY || 'TND';
export const zone = import.meta.env.VITE_EVENTO_ZONE || 'Africa/Tunis';
export const money = amount => new Intl.NumberFormat('en', { style: 'currency', currency, maximumFractionDigits: 2 }).format(amount);
export const when = value => value ? new Intl.DateTimeFormat('en-GB', {
  dateStyle: 'medium', timeStyle: 'short', timeZone: 'UTC'
}).format(new Date(value + 'Z')) : '—';
export const nowLocal = () => new Intl.DateTimeFormat('sv-SE', {
  timeZone: zone, dateStyle: 'short', timeStyle: 'medium'
}).format(new Date()).replace(' ', 'T');
export const label = value => value === 'VIP' ? value : (value || '').toLowerCase().replaceAll('_', ' ').replace(/^./, c => c.toUpperCase());
