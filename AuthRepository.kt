package com.incidentia.app.data.repository

import com.incidentia.app.data.local.UserDao
import com.incidentia.app.data.local.UserEntity
import com.incidentia.app.security.SecurityUtils

class AuthRepository(private val userDao: UserDao) {

    suspend fun login(email: String, password: String): UserEntity? {
        val user = userDao.getByEmail(email) ?: return null
        return if (SecurityUtils.verifyPassword(password, user.salt, user.claveHash)) {
            user
        } else {
            null
        }
    }

    suspend fun register(name: String, email: String, password: String): UserEntity {
        val salt = SecurityUtils.generateSalt()
        val hash = SecurityUtils.hashPassword(password, salt)
        val user = UserEntity(
            nombre = name,
            correo = email,
            salt = salt,
            claveHash = hash,
            rol = "REPORTANTE",
            creadoEn = SecurityUtils.now()
        )
        val id = userDao.insert(user)
        return user.copy(id = id)
    }

    suspend fun getUser(id: Long): UserEntity? {
        return userDao.getById(id)
    }

    suspend fun changePassword(user: UserEntity, current: String, next: String): Boolean {
        if (!SecurityUtils.verifyPassword(current, user.salt, user.claveHash)) {
            return false
        }
        val newSalt = SecurityUtils.generateSalt()
        val newHash = SecurityUtils.hashPassword(next, newSalt)
        return userDao.updatePassword(user.id, newSalt, newHash) == 1
    }
}
