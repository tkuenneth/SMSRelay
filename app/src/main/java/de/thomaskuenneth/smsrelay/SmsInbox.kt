package de.thomaskuenneth.smsrelay

class SmsInbox {

    private val messages = mutableMapOf<String, MutableList<Pair<Long, String>>>()

    @Synchronized
    fun add(address: String, order: Long, body: String) {
        messages.getOrPut(address) { mutableListOf() }.add(order to body)
    }

    @Synchronized
    fun drain(): List<Pair<String, String>> {
        val drained = messages.map { (address, parts) ->
            address to parts.sortedBy { it.first }.joinToString { it.second }
        }
        messages.clear()
        return drained
    }
}
