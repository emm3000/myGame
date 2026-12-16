import { describe, expect, it } from 'vitest'
import { BuildingContentSchema } from '../index'

const levelOne = {
  level: 1,
  cost: { money: 40, food: 0, power: 0, material: 60 },
  durationSeconds: 90,
  people: 2,
}

describe('BuildingContentSchema', () => {
  it('parses a homes level with the people it supplies', () => {
    const homes = { building: 'homes', levels: [{ ...levelOne, effect: { peopleSupplied: 20 } }] }

    expect(BuildingContentSchema.parse(homes)).toEqual(homes)
  })

  it('parses a power station level with its power rate', () => {
    const powerStation = {
      building: 'powerStation',
      levels: [{ ...levelOne, effect: { ratePerHour: 25 } }],
    }

    expect(BuildingContentSchema.parse(powerStation)).toEqual(powerStation)
  })

  it('parses a school level that names no effect', () => {
    const school = { building: 'school', levels: [levelOne] }

    expect(BuildingContentSchema.parse(school)).toEqual(school)
  })

  it('refuses a school level that still names an effect', () => {
    const school = { building: 'school', levels: [{ ...levelOne, effect: { peopleSupplied: 20 } }] }

    expect(BuildingContentSchema.safeParse(school).success).toBe(false)
  })

  it('parses an office level that names no effect', () => {
    const office = { building: 'office', levels: [levelOne] }

    expect(BuildingContentSchema.parse(office)).toEqual(office)
  })

  it('refuses an office that still hires', () => {
    const hires = { worker: { cost: levelOne.cost, durationSeconds: 120, people: 1 } }
    const office = { building: 'office', hires, levels: [levelOne] }

    expect(BuildingContentSchema.safeParse(office).success).toBe(false)
  })

  it('refuses a cost in a medieval resource', () => {
    const farm = {
      building: 'farm',
      levels: [{ ...levelOne, cost: { ...levelOne.cost, wood: 10 }, effect: { ratePerHour: 30 } }],
    }

    expect(BuildingContentSchema.safeParse(farm).success).toBe(false)
  })

  it('refuses a building the town does not have', () => {
    const sawmill = { building: 'sawmill', levels: [{ ...levelOne, effect: { ratePerHour: 30 } }] }

    expect(BuildingContentSchema.safeParse(sawmill).success).toBe(false)
  })
})
