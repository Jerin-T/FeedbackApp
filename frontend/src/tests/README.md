# Frontend Testing Instructions

Since the current environment does not have testing libraries installed, you will need to add them to your `package.json` before running the tests.

## 1. Install Dependencies

Run the following command in the `frontend` directory:

```bash
npm install -D vitest @testing-library/react @testing-library/jest-dom jsdom
```

## 2. Configure Vitest

Create a `vitest.config.js` file in the `frontend` directory (if not already present) with the following content:

```javascript
import { defineConfig } from 'vitest/config';
import react from '@vitejs/plugin-react';

export default defineConfig({
  plugins: [react()],
  test: {
    environment: 'jsdom',
    globals: true,
    setupFiles: './src/tests/setupTests.js',
  },
});
```

## 3. Create Setup File

Create `src/tests/setupTests.js` to include standard matchers:

```javascript
import '@testing-library/jest-dom';
```

## 4. Run Tests

You can now run the tests using:

```bash
npx vitest
```

The tests are located in `src/tests/`.
