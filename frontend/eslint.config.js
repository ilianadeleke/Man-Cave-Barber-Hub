// @ts-check
// MCBH frontend lint rules: lenient on purpose.
//   "error" = blocks the PR (real bugs, same spirit as the backend Qodana rules)
//   "warn"  = shown in the PR and in your editor, never blocks
// Formatting is left to Prettier (eslint-config-prettier turns off style rules).
const eslint = require('@eslint/js');
const tseslint = require('typescript-eslint');
const angular = require('angular-eslint');
const prettier = require('eslint-config-prettier/flat');

module.exports = tseslint.config(
  {
    files: ['**/*.ts'],
    extends: [
      eslint.configs.recommended,
      ...tseslint.configs.recommended,
      ...angular.configs.tsRecommended,
      prettier,
    ],
    processor: angular.processInlineTemplates,
    languageOptions: {
      // Lets the rules below use TypeScript's types (needed for null checks).
      parserOptions: { projectService: true, tsconfigRootDir: __dirname },
    },
    rules: {
      // 1. Unused imports, variables and functions
      '@typescript-eslint/no-unused-vars': [
        'error',
        {
          argsIgnorePattern: '^_', // (_event) => ... is fine
          varsIgnorePattern: '^_',
          ignoreRestSiblings: true, // const { updatedAt, ...values } = x is fine
        },
      ],

      // 2. Possible null problems and conditions that are always true/false
      // warn, not error: it trusts the types, and tests often pass partial
      // objects (role.guard.ts needs its "?? [route]" for that reason).
      '@typescript-eslint/no-unnecessary-condition': 'warn',
      eqeqeq: ['error', 'smart'], // === instead of ==, except "x == null"
      '@typescript-eslint/no-non-null-assertion': 'warn', // value!.field
      '@typescript-eslint/no-floating-promises': 'warn', // forgotten await / .catch

      // 3. Redundant or overly complicated code
      '@typescript-eslint/no-unnecessary-type-assertion': 'error',
      'no-useless-return': 'warn',
      'no-else-return': 'warn',
      'object-shorthand': 'warn',
      'prefer-template': 'warn',

      // Leftover debug logs (console.error / console.warn are allowed)
      'no-console': ['warn', { allow: ['error', 'warn'] }],
    },
  },
  {
    // Tests: allow value!.field, it's a normal way to write assertions.
    files: ['**/*.spec.ts'],
    rules: {
      '@typescript-eslint/no-non-null-assertion': 'off',
    },
  },
  {
    // Templates: Angular recommended + accessibility (your code already passes both).
    files: ['**/*.html'],
    extends: [...angular.configs.templateRecommended, ...angular.configs.templateAccessibility],
  },
);
