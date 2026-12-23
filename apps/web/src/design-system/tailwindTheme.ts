import plugin from 'tailwindcss/plugin'
import { recordingCircleKeyframes, recordingCircleUtilities } from './recordingCircleMotion'
import { soundingBarKeyframes, soundingBarUtilities } from './soundingBarMotion'
import {
  breakpoints,
  type ColorToken,
  color,
  durations,
  easings,
  heights,
  maxWidths,
  minHeights,
  palette,
  radii,
  scrollPaddings,
  sizes,
  spacing,
  strokeWidths,
  type Theme,
  type TypeStyleValues,
  transitions,
  typeFamilies,
  typeScale,
  widths,
} from './tokens'
import { workingDotKeyframes, workingDotUtilities } from './workingDotMotion'

function isColorToken(key: string): key is ColorToken {
  return key in palette
}

const colorTokens = Object.keys(palette).filter(isColorToken)

function colorsOf(tokens: ReadonlyArray<ColorToken>): Record<string, string> {
  return Object.fromEntries(tokens.map((token) => [token, color(token)]))
}

function variables(theme: Theme): Record<string, string> {
  return Object.fromEntries(colorTokens.map((token) => [`--${token}`, palette[token][theme]]))
}

const fontSize = Object.fromEntries(
  Object.entries(typeScale).map(([style, { fontSize, lineHeight, fontWeight, letterSpacing }]) => [
    style,
    [
      fontSize,
      {
        lineHeight: String(lineHeight),
        fontWeight: String(fontWeight),
        ...(letterSpacing === undefined ? {} : { letterSpacing }),
      },
    ],
  ]),
)

type TypeExtras = Record<string, string | Record<string, string>>

function typeExtrasOf({
  fontSizeFromMd,
  textTransform,
  fontVariantNumeric,
}: TypeStyleValues): TypeExtras {
  return {
    ...(textTransform === undefined ? {} : { 'text-transform': textTransform }),
    ...(fontVariantNumeric === undefined ? {} : { 'font-variant-numeric': fontVariantNumeric }),
    ...(fontSizeFromMd === undefined
      ? {}
      : { [`@media (min-width: ${breakpoints.md})`]: { 'font-size': fontSizeFromMd } }),
  }
}

const skeletonPulsePeakTowardSurface = '50%'

const skeletonPulse = {
  '@keyframes skeleton-pulse': {
    from: { 'background-color': color('surface-sunken') },
    to: {
      'background-color': `color-mix(in srgb, ${color('surface-sunken')}, ${color('surface')} ${skeletonPulsePeakTowardSurface})`,
    },
  },
}

const viewTransition = {
  ':root': { 'view-transition-name': 'none' },
  '::view-transition': { 'pointer-events': 'none' },
  '::view-transition-group(*)': {
    'animation-duration': durations.calm,
    'animation-timing-function': easings.standard,
  },
  '@media (prefers-reduced-motion: reduce)': {
    '::view-transition-group(*)': { 'animation-duration': durations.instant },
  },
}

const typeExtras = Object.fromEntries(
  Object.entries(typeScale)
    .map(([style, values]) => [`.text-${style}`, typeExtrasOf(values)] as const)
    .filter(([, extras]) => Object.keys(extras).length > 0),
)

export default plugin(
  ({ addBase, addUtilities }) => {
    addBase({
      ':root': { 'color-scheme': 'light dark', ...variables('light') },
      '@media (prefers-color-scheme: dark)': { ':root': variables('dark') },
      ':root[data-theme="light"]': { 'color-scheme': 'light', ...variables('light') },
      ':root[data-theme="dark"]': { 'color-scheme': 'dark', ...variables('dark') },
    })
    addUtilities(
      Object.fromEntries(
        Object.entries(transitions).map(([name, transition]) => [
          `.transition-${name}`,
          { transition },
        ]),
      ),
    )
    addUtilities(typeExtras)
    addBase(viewTransition)
    addBase(skeletonPulse)
    addUtilities({
      '.animate-skeleton-pulse': {
        animation: `skeleton-pulse ${durations.calm} ${easings.standard} infinite alternate`,
      },
    })
    addBase(workingDotKeyframes)
    addUtilities(workingDotUtilities)
    addBase(soundingBarKeyframes)
    addUtilities(soundingBarUtilities)
    addBase(recordingCircleKeyframes)
    addUtilities(recordingCircleUtilities)
  },
  {
    theme: {
      colors: colorsOf(colorTokens),
      spacing,
      minHeight: minHeights,
      width: widths,
      size: sizes,
      borderRadius: radii,
      fontFamily: typeFamilies,
      fontSize,
      extend: {
        borderWidth: { control: `${strokeWidths.control}px` },
        height: heights,
        maxWidth: maxWidths,
        scrollPadding: scrollPaddings,
        screens: breakpoints,
      },
    },
  },
)
