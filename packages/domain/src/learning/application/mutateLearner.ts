import type { Accounts } from '#account/domain/Accounts'
import type { DomainError } from '#DomainError'
import type { UnitOfWork } from '#platform/domain/UnitOfWork'
import type { PlayerId } from '#player/PlayerId'
import type { Result } from '#Result'

export type LearnerMutation<Stores, T> = (stores: Stores) => Promise<Result<T, DomainError>>

export const mutateLearner = <
  Stores extends { readonly accounts: Pick<Accounts, 'lockPlayer'> },
  T,
>(
  playerId: PlayerId,
  mutation: LearnerMutation<Stores, T>,
  unitOfWork: UnitOfWork<Stores>,
): Promise<Result<T, DomainError>> =>
  unitOfWork.transact(async (stores) => {
    await stores.accounts.lockPlayer(playerId)
    return mutation(stores)
  })
