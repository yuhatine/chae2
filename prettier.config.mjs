/** @type {import('prettier').Config} */
const config = {
  singleQuote: true,
  semi: false,
  trailingComma: 'none',
  printWidth: 100,
  plugins: ['prettier-plugin-tailwindcss'],
  tailwindStylesheet: './src/styles/globals.css'
}

export default config
