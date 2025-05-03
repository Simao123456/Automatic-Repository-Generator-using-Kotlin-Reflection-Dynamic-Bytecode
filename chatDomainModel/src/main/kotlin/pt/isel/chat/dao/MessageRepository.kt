package pt.isel.chat.dao

import pt.isel.Repository
import pt.isel.chat.Message

interface MessageRepository : Repository<Long, Message>
