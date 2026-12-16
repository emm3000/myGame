import type { LevelTerms } from './LevelTerms'

export type HomesLevel = LevelTerms & {
  readonly building: 'homes'
  readonly peopleSupplied: number
}

export type ProducerLevel = LevelTerms & {
  readonly building: 'farm' | 'factory' | 'powerStation'
  readonly ratePerHour: number
}

export type StorageLevel = LevelTerms & {
  readonly building: 'storage'
  readonly capacity: number
}

export type SchoolLevel = LevelTerms & {
  readonly building: 'school'
}

export type OfficeLevel = LevelTerms & {
  readonly building: 'office'
}

export type BuildingLevel = HomesLevel | ProducerLevel | StorageLevel | SchoolLevel | OfficeLevel
