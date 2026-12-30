import { linkedSignal, Resource, Signal } from '@angular/core';

/**
 * Last loaded value of a resource, kept while it reloads so the page does not flicker.
 * Signals are lazy: a value is remembered only once it has been read, as a template does.
 */
export function latestValue<T>(resource: Resource<T | undefined>): Signal<T | undefined> {
  return linkedSignal<T | undefined, T | undefined>({
    source: () => (resource.hasValue() ? resource.value() : undefined),
    computation: (value, previous) => value ?? previous?.value,
  }).asReadonly();
}
