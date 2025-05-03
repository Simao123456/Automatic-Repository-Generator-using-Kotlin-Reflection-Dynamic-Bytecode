package pt.isel.chat.dao

import pt.isel.Repository
import pt.isel.chat.User

interface UserRepository : Repository<Long, User>
