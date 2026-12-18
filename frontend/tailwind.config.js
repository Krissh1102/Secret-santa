/** Tokens taken from the brief's palette, type and shadow spec. */
export default {
  content: ['./index.html', './src/**/*.{ts,tsx}'],
  theme: { extend: {
    colors: { cream: '#FBF3E7', ink: '#141414', muted: '#4B4B4B', sun: '#FFD23F', pink: '#FF6F91', sky: '#5B8DEF', mint: '#8CE071', grape: '#B98EFF' },
    fontFamily: { display: ['"Space Grotesk"', 'sans-serif'], body: ['"DM Sans"', 'sans-serif'], mono: ['"JetBrains Mono"', 'monospace'] },
    boxShadow: { hard4: '4px 4px 0 #141414', hard6: '6px 6px 0 #141414', hard9: '9px 9px 0 #141414' },
    borderWidth: { 3: '3px' },
  } },
  plugins: [],
};
