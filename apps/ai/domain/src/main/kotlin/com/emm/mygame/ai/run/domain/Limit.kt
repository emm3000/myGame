package com.emm.mygame.ai.run.domain

sealed interface Limit {
    fun isPassedBy(count: Long): Boolean

    data object None : Limit {
        override fun isPassedBy(count: Long): Boolean = false
    }

    data class Of(val count: Long) : Limit {
        init {
            require(count > 0) { "A stated limit is at least one; a limit the vendor does not state is None: $count" }
        }

        override fun isPassedBy(count: Long): Boolean = count > this.count
    }
}
