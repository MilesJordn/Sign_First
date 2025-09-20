import { TestBed } from '@angular/core/testing';

import { DocumentSignService } from './document-sign.service';

describe('DocumentSignService', () => {
  let service: DocumentSignService;

  beforeEach(() => {
    TestBed.configureTestingModule({});
    service = TestBed.inject(DocumentSignService);
  });

  it('should be created', () => {
    expect(service).toBeTruthy();
  });
});
