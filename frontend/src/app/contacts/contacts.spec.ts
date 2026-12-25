import { TestBed } from '@angular/core/testing';
import { provideRouter } from '@angular/router';
import { Subject, of, throwError } from 'rxjs';
import { Realtime } from '../realtime/realtime';
import { Contact, ContactApi } from './contact-api';
import { Contacts } from './contacts';

describe('Contacts', () => {
  const anna = { id: 1, firstName: 'Anna', lastName: 'Muster' };
  const ben = { id: 2, firstName: 'Ben', lastName: 'Beispiel' };
  const request: Contact = {
    id: 10,
    person: anna,
    status: 'PENDING',
    incoming: true,
    conversationId: null,
  };

  /** Renders the page with a fake backend; the fakes are returned for further checks. */
  async function render(contacts: Contact[]) {
    const api = {
      getContacts: vi.fn(() => of(contacts)),
      searchPeople: vi.fn(() => of([anna, ben])),
      sendRequest: vi.fn(() => of(request)),
      acceptRequest: vi.fn(() => of(request)),
      deleteRequest: vi.fn(() => of(undefined)),
    };
    const realtime = { notifications$: new Subject(), connected$: new Subject() };
    TestBed.configureTestingModule({
      imports: [Contacts],
      providers: [
        provideRouter([]),
        { provide: ContactApi, useValue: api },
        { provide: Realtime, useValue: realtime },
      ],
    });
    const fixture = TestBed.createComponent(Contacts);
    await fixture.whenStable();
    return { fixture, api, realtime, page: fixture.nativeElement as HTMLElement };
  }

  function clickButton(page: HTMLElement, text: string) {
    const buttons = [...page.querySelectorAll('button')];
    buttons.find((button) => button.textContent?.includes(text))!.click();
  }

  it('accepts and declines received requests', async () => {
    const { page, api } = await render([request]);
    expect(page.querySelector('[data-testid="received"]')?.textContent).toContain('Anna Muster');

    clickButton(page, 'Accept');
    clickButton(page, 'Decline');

    expect(api.acceptRequest).toHaveBeenCalledWith(10);
    expect(api.deleteRequest).toHaveBeenCalledWith(10);
  });

  it('links accepted contacts to their conversation', async () => {
    const { page } = await render([{ ...request, status: 'ACCEPTED', conversationId: 7 }]);

    const link = page.querySelector('[data-testid="contact"] a');
    expect(link?.getAttribute('href')).toBe('/messages/7');
  });

  it('finds only people without an existing contact and sends them a request', async () => {
    const { fixture, page, api } = await render([request]);

    const input = page.querySelector('input')!;
    input.value = 'mu';
    input.dispatchEvent(new Event('input'));
    await vi.waitFor(() => expect(api.searchPeople).toHaveBeenCalledWith('mu'));
    await fixture.whenStable();

    const results = page.querySelectorAll('[data-testid="search-result"]');
    expect(results.length).toBe(1);
    expect(results[0].textContent).toContain('Ben Beispiel');

    clickButton(page, 'Connect');
    expect(api.sendRequest).toHaveBeenCalledWith(2);
  });

  it('reloads when a contact request arrives in real time', async () => {
    const { api, realtime } = await render([]);

    realtime.notifications$.next({ type: 'MESSAGE' });
    expect(api.getContacts).toHaveBeenCalledTimes(1);

    realtime.notifications$.next({ type: 'CONNECTION_REQUEST' });
    expect(api.getContacts).toHaveBeenCalledTimes(2);
  });

  it('shows an error when an action fails', async () => {
    const { fixture, page, api } = await render([request]);
    api.acceptRequest.mockReturnValue(throwError(() => new Error('404')));

    clickButton(page, 'Accept');
    await fixture.whenStable();

    expect(page.querySelector('[data-testid="error"]')).not.toBeNull();
  });
});
