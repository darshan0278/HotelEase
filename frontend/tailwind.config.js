/** @type {import('tailwindcss').config} */
module.exports = {
  content: [
    "./index.html",
    "./src/**/*.{js,ts,jsx,tsx}",
  ],
  theme: {
    extend: {
      colors: {
        primary: "#1e3a5f",
        secondary: "#2c6fad",
        accent: "#e8a838",
        light: "#f5f7fa",
        dark: "#2d3748",
        muted: "#718096",
      }
    },
  },
  plugins: [],
}