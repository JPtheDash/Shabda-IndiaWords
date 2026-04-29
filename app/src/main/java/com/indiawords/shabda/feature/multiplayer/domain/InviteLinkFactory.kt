package com.indiawords.shabda.feature.multiplayer.domain

class InviteLinkFactory(
    private val baseUrl: String,
) {
    fun build(inviteId: String): String {
        return baseUrl.trimEnd('/') + "/invite/" + inviteId
    }
}
