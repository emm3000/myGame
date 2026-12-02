package com.emm.mygame.ai.run.domain

@JvmInline
value class Vendor(val name: String) {
    init {
        require(name.isNotBlank()) { "A vendor's name is never blank" }
    }
}
