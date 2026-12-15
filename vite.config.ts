import { UserConfigFn } from 'vite';
import { overrideVaadinConfig } from './vite.generated';

const customConfig: UserConfigFn = (env) => ({
  build: {
    // Menyertakan source map pada build production (audit Lighthouse "valid-source-maps")
    sourcemap: true,
  },
});

export default overrideVaadinConfig(customConfig);