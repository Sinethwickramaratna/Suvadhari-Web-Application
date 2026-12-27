// Notification feed (the notification_api microservice). Same session as the rest of the app.
import { apiFetch, NOTIFICATION_API_BASE_URL } from './http';

const call = (path, options = {}) => apiFetch(path, { ...options, baseUrl: NOTIFICATION_API_BASE_URL });

/** {items, unreadCount, nextCursor}; pass nextCursor as `before` for the next page. */
export const getNotifications = ({ limit = 20, before } = {}) =>
    call(`/notifications?limit=${limit}${before ? `&before=${encodeURIComponent(before)}` : ''}`);
export const markNotificationRead = (id) => call(`/notifications/${id}/read`, { method: 'POST' });
export const markAllNotificationsRead = () => call('/notifications/read-all', { method: 'POST' });
export const dismissNotification = (id) => call(`/notifications/${id}`, { method: 'DELETE' });
export const clearNotifications = () => call('/notifications/clear', { method: 'POST' });
