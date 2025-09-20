import { ComponentFixture, TestBed } from '@angular/core/testing';

import { SignatureAiComponent } from './signature-ai.component';

describe('SignatureAiComponent', () => {
  let component: SignatureAiComponent;
  let fixture: ComponentFixture<SignatureAiComponent>;

  beforeEach(async () => {
    await TestBed.configureTestingModule({
      imports: [SignatureAiComponent]
    })
    .compileComponents();

    fixture = TestBed.createComponent(SignatureAiComponent);
    component = fixture.componentInstance;
    fixture.detectChanges();
  });

  it('should create', () => {
    expect(component).toBeTruthy();
  });
});
