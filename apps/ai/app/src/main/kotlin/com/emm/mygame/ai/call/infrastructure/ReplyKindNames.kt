package com.emm.mygame.ai.call.infrastructure

import com.emm.mygame.ai.call.domain.ReplyKind

internal val replyKindsByName: Map<String, ReplyKind> = mapOf(
    "plain" to ReplyKind.Plain,
    "mistake" to ReplyKind.Mistake,
    "misheard" to ReplyKind.Misheard,
    "spanish" to ReplyKind.Spanish,
    "insult" to ReplyKind.Insult,
    "order" to ReplyKind.Order,
    "private_detail" to ReplyKind.PrivateDetail,
    "asks_if_person" to ReplyKind.AsksIfPerson,
)

internal val namesByReplyKind: Map<ReplyKind, String> =
    replyKindsByName.entries.associate { (name: String, kind: ReplyKind) -> kind to name }
