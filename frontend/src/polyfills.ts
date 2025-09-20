// src/polyfills.ts
// Alias Node 'global' -> objet global du navigateur
(globalThis as any).global = globalThis;

// (facultatif mais utile pour d'autres libs legacy)
(window as any).process = (window as any).process ?? { env: {} };
console.log('polyfills loaded', typeof (globalThis as any).global);
(globalThis as any).global = globalThis;
