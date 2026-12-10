import { afterEach, describe, expect, it, vi } from 'vitest';
import { api } from './api';

afterEach(() => {
  vi.unstubAllGlobals();
  vi.restoreAllMocks();
});

describe('api client', () => {
  it('sends JSON content type by default', async () => {
    const fetchMock = vi.fn().mockResolvedValue(new Response('{}'));
    vi.stubGlobal('fetch', fetchMock);

    await api('/api/categories');

    expect(fetchMock).toHaveBeenCalledWith('/api/categories', {
      headers: { 'Content-Type': 'application/json' }
    });
  });

  it('adds the bearer token when a session token is supplied', async () => {
    const fetchMock = vi.fn().mockResolvedValue(new Response('{}'));
    vi.stubGlobal('fetch', fetchMock);

    await api('/api/bookings/my', { token: 'jwt-token' });

    expect(fetchMock.mock.calls[0][1].headers.Authorization).toBe('Bearer jwt-token');
  });

  it('allows callers to override default headers', async () => {
    const fetchMock = vi.fn().mockResolvedValue(new Response('{}'));
    vi.stubGlobal('fetch', fetchMock);

    await api('/api/custom', { headers: { Accept: 'application/problem+json' } });

    expect(fetchMock.mock.calls[0][1].headers).toEqual({
      'Content-Type': 'application/json',
      Accept: 'application/problem+json'
    });
  });

  it('passes request options such as method and body to fetch', async () => {
    const fetchMock = vi.fn().mockResolvedValue(new Response('{}'));
    vi.stubGlobal('fetch', fetchMock);
    const body = JSON.stringify({ name: 'Test' });

    await api('/api/example', { method: 'POST', body });

    expect(fetchMock.mock.calls[0][1]).toMatchObject({ method: 'POST', body });
  });

  it('parses a JSON response body', async () => {
    vi.stubGlobal('fetch', vi.fn().mockResolvedValue(
      new Response(JSON.stringify({ id: 7, name: 'Cleaning' }))
    ));

    await expect(api('/api/categories')).resolves.toEqual({ id: 7, name: 'Cleaning' });
  });

  it('returns plain text when the response is not JSON', async () => {
    vi.stubGlobal('fetch', vi.fn().mockResolvedValue(new Response('service ready')));

    await expect(api('/api/health')).resolves.toBe('service ready');
  });

  it('returns null for an empty successful response', async () => {
    vi.stubGlobal('fetch', vi.fn().mockResolvedValue(new Response(null, { status: 204 })));

    await expect(api('/api/logout', { method: 'POST' })).resolves.toBeNull();
  });

  it('uses the API message for JSON errors', async () => {
    vi.stubGlobal('fetch', vi.fn().mockResolvedValue(
      new Response(JSON.stringify({ message: 'Booking time is unavailable' }), { status: 409 })
    ));

    await expect(api('/api/bookings')).rejects.toThrow('Booking time is unavailable');
  });

  it('falls back to the API error field when message is absent', async () => {
    vi.stubGlobal('fetch', vi.fn().mockResolvedValue(
      new Response(JSON.stringify({ error: 'Access denied' }), { status: 403 })
    ));

    await expect(api('/api/providers/me')).rejects.toThrow('Access denied');
  });

  it('uses a plain-text error response as the error message', async () => {
    vi.stubGlobal('fetch', vi.fn().mockResolvedValue(
      new Response('Not found', { status: 404 })
    ));

    await expect(api('/api/missing')).rejects.toThrow('Not found');
  });

  it('uses the HTTP status when an error body has no message', async () => {
    vi.stubGlobal('fetch', vi.fn().mockResolvedValue(
      new Response('{}', { status: 503 })
    ));

    await expect(api('/api/unavailable')).rejects.toThrow('Request failed (503)');
  });

  it('preserves the HTTP status on API errors', async () => {
    vi.stubGlobal('fetch', vi.fn().mockResolvedValue(
      new Response(JSON.stringify({ message: 'Profile not found' }), { status: 404 })
    ));

    await expect(api('/api/providers/me')).rejects.toMatchObject({
      message: 'Profile not found',
      status: 404
    });
  });

  it('forwards an AbortSignal to fetch so stale session requests can be cancelled', async () => {
    const controller = new AbortController();
    const fetchMock = vi.fn().mockResolvedValue(new Response('{}'));
    vi.stubGlobal('fetch', fetchMock);

    await api('/api/providers/available', { token: 'jwt-token', signal: controller.signal });

    expect(fetchMock.mock.calls[0][1].signal).toBe(controller.signal);
  });

  it('propagates network failures to the caller', async () => {
    vi.stubGlobal('fetch', vi.fn().mockRejectedValue(new TypeError('Network unavailable')));

    await expect(api('/api/categories')).rejects.toThrow('Network unavailable');
  });
});
