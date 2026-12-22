package com.example

import com.example.core.AppUpdateManager
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AppUpdateManagerTest {

    @Test
    fun isNewerVersion_detectsNewPatchMinorAndMajor() {
        assertTrue(AppUpdateManager.isNewerVersion("v1.0.1", "v1.0.0"))
        assertTrue(AppUpdateManager.isNewerVersion("v1.1.0", "v1.0.12"))
        assertTrue(AppUpdateManager.isNewerVersion("v2.0.0", "v1.21.12"))
        assertTrue(AppUpdateManager.isNewerVersion("1.2.3", "v1.2.2"))
    }

    @Test
    fun isNewerVersion_rejectsEqualAndDowngrade() {
        assertFalse(AppUpdateManager.isNewerVersion("v1.0.0", "v1.0.0"))
        assertFalse(AppUpdateManager.isNewerVersion("v1.0.5", "v1.0.6"))
        assertFalse(AppUpdateManager.isNewerVersion("v1.0.12", "v1.1.0"))
        assertFalse(AppUpdateManager.isNewerVersion("v1.21.12", "v2.0.0"))
    }

    @Test
    fun isNewerVersion_rejectsInvalidTags() {
        assertFalse(AppUpdateManager.isNewerVersion("latest", "v1.0.0"))
        assertFalse(AppUpdateManager.isNewerVersion("", "v1.0.0"))
    }

    @Test
    fun isValidRepo_validatesOwnerRepoFormat() {
        assertTrue(AppUpdateManager.isValidRepo("kullanici/fikirden-rehberlik"))
        assertTrue(AppUpdateManager.isValidRepo("My_Org/App.Android-1"))
        assertFalse(AppUpdateManager.isValidRepo(""))
        assertFalse(AppUpdateManager.isValidRepo("sadece-repo"))
        assertFalse(AppUpdateManager.isValidRepo("https://github.com/a/b"))
        assertFalse(AppUpdateManager.isValidRepo("a/b/c"))
    }
}
