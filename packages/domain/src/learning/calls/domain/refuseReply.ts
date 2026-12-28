import type { DomainError } from '#DomainError'
import { err, ok, type Result } from '#Result'
import { textFaultOf } from '../../feedback/domain/textFaultOf'
import type { CallExchange } from './CallTurn'
import type { ReplyFault } from './ReplyFault'

const REPLY_MAX_CHARACTERS = 300

const LINE_MAX_CHARACTERS = 200

const exchangeFaultOf = ({ reply, line }: CallExchange): ReplyFault | undefined =>
  textFaultOf(reply, REPLY_MAX_CHARACTERS) ??
  ([...line].length > LINE_MAX_CHARACTERS ? 'tooLong' : undefined)

const replyFaultOf = (
  reply: string,
  exchanges: ReadonlyArray<CallExchange>,
): ReplyFault | undefined =>
  textFaultOf(reply, REPLY_MAX_CHARACTERS) ??
  exchanges.map((exchange) => exchangeFaultOf(exchange)).find((fault) => fault !== undefined)

export const refuseReply = (
  reply: string,
  exchanges: ReadonlyArray<CallExchange>,
): Result<void, DomainError> => {
  const fault = replyFaultOf(reply, exchanges)
  return fault === undefined ? ok(undefined) : err({ kind: 'ReplyRefused', fault })
}
