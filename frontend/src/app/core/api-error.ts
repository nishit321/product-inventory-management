import { HttpErrorResponse, HttpInterceptorFn } from '@angular/common/http';
import { catchError, throwError } from 'rxjs';

/** A failed API call, with a message that can be shown to the user. */
export class ApiError extends Error {
  constructor(
    message: string,
    readonly status: number,
  ) {
    super(message);
    this.name = 'ApiError';
  }
}

/** Converts every HTTP failure to an ApiError, so features never parse error responses. */
export const apiErrorInterceptor: HttpInterceptorFn = (request, next) =>
  next(request).pipe(
    catchError((error: HttpErrorResponse) =>
      throwError(() => new ApiError(toMessage(error), error.status)),
    ),
  );

function toMessage(error: HttpErrorResponse): string {
  // The backend sends RFC 9457 problem details; a proxy in between may send HTML.
  const detail: unknown = error.error?.detail;
  if (typeof detail === 'string' && detail) {
    return detail;
  }
  switch (error.status) {
    case 413:
      return 'The file is too large.';
    case 0:
    case 502:
    case 503:
    case 504:
      return 'The server cannot be reached. Please try again in a moment.';
    default:
      return 'Something went wrong. Please try again.';
  }
}
