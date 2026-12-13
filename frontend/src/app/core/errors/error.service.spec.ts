import { TestBed } from '@angular/core/testing';
import { ErrorService } from './error.service';

describe('ErrorService', () => {
  let service: ErrorService;

  beforeEach(() => {
    service = TestBed.inject(ErrorService);
  });

  it('shows and dismisses a message', () => {
    service.show('errors.unexpected');
    expect(service.notices().length).toBe(1);

    service.dismiss(service.notices()[0].id);
    expect(service.notices()).toEqual([]);
  });

  it('does not show the same message twice at once', () => {
    service.show('errors.network');
    service.show('errors.network');
    expect(service.notices().length).toBe(1);
  });

  it('keeps at most 3 messages, dropping the oldest', () => {
    ['errors.a', 'errors.b', 'errors.c', 'errors.d'].forEach((key) => service.show(key));
    expect(service.notices().map((n) => n.messageKey)).toEqual([
      'errors.b',
      'errors.c',
      'errors.d',
    ]);
  });

  it('keeps the request ID of an AppError', () => {
    service.show({
      status: 500,
      messageKey: 'errors.unexpected',
      message: null,
      fieldErrors: {},
      requestId: 'abc',
    });
    expect(service.notices()[0].requestId).toBe('abc');
  });

  it('does not show the same server message twice at once', () => {
    const conflict = {
      status: 409,
      messageKey: 'errors.conflict',
      message: 'This record already exists.',
      fieldErrors: {},
      requestId: null,
    };
    service.show(conflict);
    service.show({ ...conflict, requestId: 'other' });
    expect(service.notices().length).toBe(1);
    expect(service.notices()[0].requestId).toBe('other');
  });
});
