import { TestBed } from '@angular/core/testing';
import { App } from './app';

describe('App', () => {
  it('renders the router outlet', () => {
    const fixture = TestBed.createComponent(App);
    expect(fixture.nativeElement.querySelector('router-outlet')).not.toBeNull();
  });
});
