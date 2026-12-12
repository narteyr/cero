package com.crunchy.cero.ui.components

import org.junit.Assert.assertEquals
import org.junit.Test

class UserAvatarTest {

    @Test
    fun legacyAnimalOnly() {
        assertEquals(UserAvatar(AvatarAnimal.Owl), UserAvatar.parse("Owl", "u1"))
    }

    @Test
    fun animalWithBackground() {
        assertEquals(UserAvatar(AvatarAnimal.Cat, AvatarBackground.Mint), UserAvatar.parse("Cat.Mint", "u1"))
    }

    @Test
    fun photoKeepsFallbackAnimal() {
        val avatar = UserAvatar(AvatarAnimal.Frog, AvatarBackground.Sky, AvatarPhoto("u1", 1765500000000))
        assertEquals("Frog.Sky.p1765500000000", avatar.encode())
        assertEquals(avatar, UserAvatar.parse(avatar.encode(), "u1"))
    }

    @Test
    fun unknownValueFallsBackToKey() {
        assertEquals(UserAvatar.forKey("u1"), UserAvatar.parse("Dragon", "u1"))
        assertEquals(UserAvatar.forKey("u1"), UserAvatar.parse(null, "u1"))
    }

    @Test
    fun encodedValueMatchesServerRule() {
        val rule = Regex("^[A-Za-z]{1,32}(\\.[A-Za-z]{1,32})?(\\.p[0-9]{1,20})?$")
        listOf(
            UserAvatar(AvatarAnimal.Fox),
            UserAvatar(AvatarAnimal.Fox, AvatarBackground.Lilac),
            UserAvatar(AvatarAnimal.Fox, AvatarBackground.Lilac, AvatarPhoto("u1", System.currentTimeMillis())),
        ).forEach { assert(rule.matches(it.encode())) { it.encode() } }
    }
}
