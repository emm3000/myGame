export const stock = { amount: 300, ratePerHour: 12.5, capacity: 1000, fullAt: null }

const idle = { level: 0, nextLevel: null }

export const earnedFood = {
  lessonId: 'lesson-1',
  resource: 'food',
  ratePercent: 5,
  earnedAt: '2026-11-23T09:10:00.000Z',
}

export const workerTerms = {
  cost: { money: 40, food: 0, power: 0, material: 0 },
  secondsPerHire: 60,
  people: 1,
  requiredOfficeLevel: 1,
}

export const truckTerms = {
  cost: { money: 80, food: 40, power: 40, material: 60 },
  secondsPerHire: 180,
  people: 1,
  requiredOfficeLevel: 3,
}

export const overview = (overrides: Record<string, unknown> = {}): Record<string, unknown> => ({
  name: 'Maple Falls',
  label: 'town',
  site: { region: 1, area: 1, site: 1 },
  terrain: 'fields',
  season: null,
  stocks: { money: stock, food: stock, power: stock, material: stock },
  people: { supplied: 10, free: 4, atWork: 6 },
  buildings: {
    homes: { level: 1, nextLevel: null },
    farm: idle,
    factory: idle,
    powerStation: idle,
    storage: idle,
    school: { level: 1, nextLevel: null },
    office: idle,
  },
  work: { slot: null, waitingList: [], cap: 4 },
  hiring: {
    order: null,
    hires: { worker: 2, truck: 0 },
    terms: { worker: workerTerms, truck: truckTerms },
  },
  job: null,
  skills: [earnedFood],
  stableWordCount: 12,
  retainedWordCount: 4,
  tip: null,
  away: null,
  readAt: '2026-11-10T08:58:00.000Z',
  ...overrides,
})
