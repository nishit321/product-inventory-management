import { HttpClient, provideHttpClient, withInterceptors } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';
import { ApiError, apiErrorInterceptor } from './api-error';

describe('apiErrorInterceptor', () => {
  function failWith(body: object | string, status: number): ApiError {
    TestBed.configureTestingModule({
      providers: [
        provideHttpClient(withInterceptors([apiErrorInterceptor])),
        provideHttpClientTesting(),
      ],
    });
    let result: unknown;
    TestBed.inject(HttpClient)
      .get('/api')
      .subscribe({ error: (error: unknown) => (result = error) });
    TestBed.inject(HttpTestingController)
      .expectOne('/api')
      .flush(body, { status, statusText: 'Error' });
    return result as ApiError;
  }

  it('uses the problem detail sent by the backend', () => {
    const error = failWith({ detail: 'The file is empty.' }, 400);
    expect(error).toBeInstanceOf(ApiError);
    expect(error.message).toBe('The file is empty.');
    expect(error.status).toBe(400);
  });

  it('falls back to a readable message for proxy errors', () => {
    expect(failWith('<html></html>', 502).message).toContain('cannot be reached');
  });
});
