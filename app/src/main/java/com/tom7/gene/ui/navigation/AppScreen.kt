package com.tom7.gene.ui.navigation

const val CHAT_TALK = "talk"
const val CHAT_ASK = "ask"

sealed interface AppScreen {
    data object Home : AppScreen
    /** Global search across people, chats, and memories. */
    data object GlobalSearch : AppScreen
    /** Obsidian-style people relationship graph. Optionally focus a person. */
    data class RelationshipGraph(val selectedPersonId: Long? = null) : AppScreen
    /** [openCapture] jumps straight into memory capture after picking a person. */
    data class PersonDetail(val id: Long, val openCapture: Boolean = false) : AppScreen
    data class Chat(val personId: Long, val sessionId: Long?, val mode: String = CHAT_TALK) : AppScreen
    data class GroupChat(val sessionId: Long) : AppScreen
    data class GroupDetails(val sessionId: Long) : AppScreen
    data class GroupMemories(val sessionId: Long) : AppScreen
    data object NewGroupChat : AppScreen
    data object CreateNewBot : AppScreen
    data class Search(val personId: Long) : AppScreen
    data class AllChats(val personId: Long) : AppScreen
    data class Calendar(val personId: Long) : AppScreen
    data class MemoryDetail(
        val personId: Long,
        val memoryId: Long,
        val returnGroupSessionId: Long? = null
    ) : AppScreen
    /**
     * @param returnChatSessionId / [returnChatMode] set when opened from chat so back returns there.
     */
    data class AllMemories(
        val personId: Long,
        val returnChatSessionId: Long? = null,
        val returnChatMode: String = CHAT_TALK,
        val openedFromChat: Boolean = false
    ) : AppScreen
    data object Settings : AppScreen
}
