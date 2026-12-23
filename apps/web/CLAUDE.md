# apps/web-next

The web in production, on Next.js. `apps/web` is the old one, kept only to go back. The map and the data rule are in `ARCHITECTURE.md`.

## Commands

- `API_URL=http://127.0.0.1:<port> WEB_PORT=<port> pnpm --filter @mygame/web-next dev`: the dev server. Neither variable has a default, and a busy port fails.
- `API_URL=<address> pnpm --filter @mygame/web-next build`, then `start` with `API_URL` and `WEB_PORT`: the production build.
- `pnpm --filter @mygame/web-next test` and `typecheck`: neither needs `API_URL`.

## Gotchas

- The address of `/api/*` is fixed at build. `start` refuses to run without `API_URL` but ignores a new value: build again.
- Android's values are written from `src/design-system/tokens.ts`, and its drawings from `android-export/places/`. After editing one, run `pnpm --filter @mygame/web-next tokens` or `drawables`: a test fails until you do. `apps/web` holds a copy of `tokens.ts`: copy the change there.
- The tokens replace Tailwind's default colors and spacing, so `bg-red-500` or `p-7` emit nothing and nothing fails.
