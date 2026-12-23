import { pickedThemeKey } from './pickedTheme'

export const firstPaintThemeScript = `try{const kept=localStorage.getItem('${pickedThemeKey}');if(kept==='light'||kept==='dark')document.documentElement.dataset.theme=kept}catch{}`
