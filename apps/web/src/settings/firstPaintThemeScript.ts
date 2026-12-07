import { themeStorageKey } from './themeStorageKey'

export const firstPaintThemeScript = `try{const stored=localStorage.getItem('${themeStorageKey}');if(stored==='light'||stored==='dark')document.documentElement.dataset.theme=stored}catch{}`
